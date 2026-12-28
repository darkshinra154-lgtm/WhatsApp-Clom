package com.example.whatsapp.presentation.business

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.CatalogProduct
import com.example.whatsapp.models.OrderStatus
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessToolsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        strings.catalog,
        "${strings.cart} (${snapshot.cart.sumOf { it.quantity }})",
        strings.quickReplies,
        strings.labels,
        strings.businessProfile
    )

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surface,
                    titleContentColor = colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { navHostController.popBackStack() },
                        modifier = Modifier.testTag("business_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = strings.businessTools,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("business_tab_$idx")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> CatalogTab(platformViewModel)
                    1 -> CartOrdersTab(platformViewModel)
                    2 -> AutoAndQuickRepliesTab(platformViewModel)
                    3 -> LabelsTab(platformViewModel)
                    4 -> BusinessProfileTab(platformViewModel, onSaved = {
                        Toast.makeText(context, strings.done, Toast.LENGTH_SHORT).show()
                    })
                }
            }
        }
    }
}

@Composable
private fun CatalogTab(platformViewModel: PlatformViewModel) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    var editing by remember { mutableStateOf<CatalogProduct?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = {
                    editing = null
                    showDialog = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_product_button")
            ) {
                Icon(Icons.Outlined.Add, null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.addProduct)
            }
        }

        items(snapshot.catalog, key = { it.id }) { product ->
            Card(
                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!product.imageUri.isNullOrBlank()) {
                            AsyncImage(
                                model = product.imageUri,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.ShoppingBag,
                                    null,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${"%.2f".format(product.price)} ${product.currency} • ${product.category}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary
                            )
                            if (product.description.isNotBlank()) {
                                Text(
                                    text = product.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = product.isAvailable,
                            onClick = { platformViewModel.toggleProductAvailability(product.id) },
                            label = { Text(if (product.isAvailable) strings.available else strings.outOfStock) }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = {
                            editing = product
                            showDialog = true
                        }) {
                            Icon(Icons.Outlined.Edit, strings.edit)
                        }
                        IconButton(onClick = { platformViewModel.deleteProduct(product.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, strings.delete, tint = colorScheme.error)
                        }
                    }

                    FilledTonalButton(
                        enabled = product.isAvailable,
                        onClick = {
                            platformViewModel.addToCart(product.id)
                            Toast.makeText(context, "${product.name} → ${strings.cart}", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.AddShoppingCart, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addToCart)
                    }
                }
            }
        }
    }

    if (showDialog) {
        val current = editing
        var name by remember(current) { mutableStateOf(current?.name ?: "") }
        var desc by remember(current) { mutableStateOf(current?.description ?: "") }
        var priceText by remember(current) { mutableStateOf(current?.price?.toString() ?: "") }
        var sku by remember(current) { mutableStateOf(current?.sku ?: "") }
        var category by remember(current) { mutableStateOf(current?.category ?: "General") }
        var imageUri by remember(current) { mutableStateOf(current?.imageUri) }

        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
            if (uri != null) imageUri = uri.toString()
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (current == null) strings.addProduct else strings.edit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.productName) }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.channelDescription) }, maxLines = 2)
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text(strings.price) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text(strings.sku) }, singleLine = true)
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(strings.category) }, singleLine = true)
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.photoVideo)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && (priceText.toDoubleOrNull() ?: -1.0) >= 0.0,
                    onClick = {
                        platformViewModel.upsertProduct(
                            CatalogProduct(
                                id = current?.id ?: "prd_${UUID.randomUUID().toString().take(6)}",
                                name = name.trim(),
                                description = desc.trim(),
                                price = priceText.toDoubleOrNull() ?: 0.0,
                                sku = sku.trim(),
                                category = category.trim().ifBlank { "General" },
                                isAvailable = current?.isAvailable ?: true,
                                imageUri = imageUri
                            )
                        )
                        showDialog = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun CartOrdersTab(platformViewModel: PlatformViewModel) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    var discountText by remember { mutableStateOf("0") }
    var shippingText by remember { mutableStateOf("5") }
    var customerName by remember { mutableStateOf("") }

    val subtotal = snapshot.cart.sumOf { item ->
        val p = snapshot.catalog.find { it.id == item.productId }
        (p?.price ?: 0.0) * item.quantity
    }
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 90.0)
    val shipping = (shippingText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val grandTotal = if (snapshot.cart.isEmpty()) 0.0 else subtotal * (1.0 - discount / 100.0) + shipping

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (snapshot.cart.isEmpty()) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Text(
                        text = strings.emptyCart,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    )
                }
            }
        } else {
            items(snapshot.cart, key = { it.productId }) { item ->
                val product = snapshot.catalog.find { it.id == item.productId }
                if (product != null) {
                    Surface(color = colorScheme.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${"%.2f".format(product.price * item.quantity)} ${product.currency}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.primary
                                )
                            }
                            IconButton(onClick = { platformViewModel.updateCartQuantity(product.id, -1) }) {
                                Icon(Icons.Outlined.Remove, strings.delete)
                            }
                            Text("${item.quantity}", fontWeight = FontWeight.Bold)
                            IconButton(onClick = { platformViewModel.updateCartQuantity(product.id, 1) }) {
                                Icon(Icons.Outlined.Add, strings.addToCart)
                            }
                        }
                    }
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = { Text(strings.profile) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = discountText,
                                onValueChange = { discountText = it },
                                label = { Text(strings.discount) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = shippingText,
                                onValueChange = { shippingText = it },
                                label = { Text(strings.shipping) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "${strings.total}: ${"%.2f".format(grandTotal)} USD",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary
                        )
                        Button(
                            onClick = {
                                val order = platformViewModel.placeOrder(discount, shipping, customerName)
                                if (order != null) {
                                    Toast.makeText(context, "${strings.orders}: ${order.id}", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("place_order_button")
                        ) {
                            Text(strings.placeOrder)
                        }
                    }
                }
            }
        }

        if (snapshot.orders.isNotEmpty()) {
            item {
                Text(strings.orders, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(snapshot.orders, key = { it.id }) { order ->
                Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(order.id, fontWeight = FontWeight.Bold)
                            Text("${"%.2f".format(order.total)} ${order.currency}", color = colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Text(order.customerName, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OrderStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = order.status == st,
                                    onClick = { platformViewModel.updateOrderStatus(order.id, st) },
                                    label = { Text(st.name, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoAndQuickRepliesTab(platformViewModel: PlatformViewModel) {
    val strings = LocalAppStrings.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    val s = snapshot.settings
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.greetingMessage, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = s.greetingEnabled,
                            onCheckedChange = { platformViewModel.updateSettings { c -> c.copy(greetingEnabled = it) } }
                        )
                    }
                    OutlinedTextField(
                        value = s.greetingText,
                        onValueChange = { platformViewModel.updateSettings { c -> c.copy(greetingText = it) } },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.awayMessage, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = s.awayEnabled,
                            onCheckedChange = { platformViewModel.updateSettings { c -> c.copy(awayEnabled = it) } }
                        )
                    }
                    OutlinedTextField(
                        value = s.awayText,
                        onValueChange = { platformViewModel.updateSettings { c -> c.copy(awayText = it) } },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        item {
            Button(
                onClick = { showAdd = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_quick_reply_button")
            ) {
                Icon(Icons.Outlined.Add, null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.addQuickReply)
            }
        }
        items(snapshot.quickReplies, key = { it.id }) { qr ->
            Surface(color = colorScheme.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(qr.shortcut, color = colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(qr.message, style = MaterialTheme.typography.bodyMedium)
                        Text(qr.category, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { platformViewModel.deleteQuickReply(qr.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, strings.delete)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var shortcut by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("Support") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(strings.addQuickReply) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shortcut, onValueChange = { shortcut = it }, label = { Text(strings.shortcut) }, singleLine = true)
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text(strings.messageHint) }, maxLines = 3)
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text(strings.category) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = shortcut.isNotBlank() && msg.isNotBlank(),
                    onClick = {
                        platformViewModel.upsertQuickReply(shortcut, msg, cat)
                        showAdd = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun LabelsTab(platformViewModel: PlatformViewModel) {
    val strings = LocalAppStrings.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    val palette = listOf(0xFF008169L, 0xFF2563EBL, 0xFF7C3AEDL, 0xFFD97706L, 0xFFDC2626L, 0xFF0891B2L)
    var colorHex by remember { mutableLongStateOf(palette.first()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.addLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(if (colorHex == hex) 3.dp else 0.dp, colorScheme.onSurface, CircleShape)
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            platformViewModel.addLabel(name, colorHex)
                            name = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(strings.addLabel) }
                }
            }
        }
        items(snapshot.labels, key = { it.id }) { label ->
            Surface(color = colorScheme.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(label.colorHex)))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(label.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { platformViewModel.deleteLabel(label.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, strings.delete)
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessProfileTab(platformViewModel: PlatformViewModel, onSaved: () -> Unit) {
    val strings = LocalAppStrings.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val bp = snapshot.businessProfile
    var name by remember(bp) { mutableStateOf(bp.businessName) }
    var category by remember(bp) { mutableStateOf(bp.category) }
    var desc by remember(bp) { mutableStateOf(bp.description) }
    var address by remember(bp) { mutableStateOf(bp.address) }
    var email by remember(bp) { mutableStateOf(bp.email) }
    var website by remember(bp) { mutableStateOf(bp.website) }
    var hours by remember(bp) { mutableStateOf(bp.workingHours) }
    var holiday by remember(bp) { mutableStateOf(bp.holidayNote) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.businessProfile) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(strings.category) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.channelDescription) }, maxLines = 3, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.address) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = website, onValueChange = { website = it }, label = { Text(strings.website) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text(strings.workingHours) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(value = holiday, onValueChange = { holiday = it }, label = { Text(strings.optional) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    platformViewModel.saveBusinessProfile(
                        bp.copy(
                            businessName = name.trim(),
                            category = category.trim(),
                            description = desc.trim(),
                            address = address.trim(),
                            email = email.trim(),
                            website = website.trim(),
                            workingHours = hours.trim(),
                            holidayNote = holiday.trim()
                        )
                    )
                    onSaved()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_business_profile_button")
            ) { Text(strings.save) }
        }
    }
}
