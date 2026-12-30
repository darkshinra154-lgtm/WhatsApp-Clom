package com.example.whatsapp.presentation.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.rememberAsyncImagePainter
import com.example.whatsapp.R
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PhoneAuthViewModel
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun userProfilesetScreen(
    phoneAuthViewModel: PhoneAuthViewModel = hiltViewModel(),
    navHostController: NavHostController,
    isSetupMode: Boolean = false,
    platformViewModel: PlatformViewModel? = null
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var optionalPhone by remember { mutableStateOf("") }
    var profileImageUri by remember { mutableStateOf<Uri?>(null) }
    var bitmapImage by remember { mutableStateOf<Bitmap?>(null) }
    var isEditing by remember { mutableStateOf(isSetupMode) }

    val context = LocalContext.current
    val firebaseAuth = Firebase.auth
    val currentUser = firebaseAuth.currentUser
    val verifiedPhoneNumber = currentUser?.phoneNumber ?: ""
    val userEmail = currentUser?.email ?: ""
    val userid = currentUser?.uid ?: ""
    val sharedPrefs = remember(context) {
        context.getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)
    }
    val isGuestMode = userid.isEmpty() && sharedPrefs.getBoolean("isGuestMode", false)
    val snapshot = platformViewModel?.snapshot?.collectAsStateWithLifecycle()?.value

    LaunchedEffect(userid, isSetupMode, isGuestMode) {
        if (userid.isNotEmpty()) {
            if (verifiedPhoneNumber.isNotEmpty() && optionalPhone.isEmpty()) {
                optionalPhone = verifiedPhoneNumber
            }
            if (!isSetupMode) {
                phoneAuthViewModel.getUserProfile(userid) { userProfile ->
                    if (userProfile != null) {
                        name = userProfile.name
                        status = userProfile.status
                        optionalPhone = userProfile.phoneNumber.ifEmpty { verifiedPhoneNumber }
                        userProfile.profileImage?.let { base64Image ->
                            val bitmap = phoneAuthViewModel.base64ToBitmap(base64Image)
                            if (bitmap != null) {
                                bitmapImage = bitmap
                            }
                        }
                    }
                }
            }
        } else if (isGuestMode) {
            name = sharedPrefs.getString("guestName", "") ?: ""
            status = sharedPrefs.getString("guestStatus", "") ?: ""
            optionalPhone = sharedPrefs.getString("guestPhone", "") ?: ""
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            profileImageUri = uri
            uri?.let {
                try {
                    bitmapImage = if (Build.VERSION.SDK_INT < 28) {
                        @Suppress("DEPRECATION")
                        android.provider.MediaStore.Images.Media.getBitmap(context.contentResolver, it)
                    } else {
                        val source = ImageDecoder.createSource(context.contentResolver, it)
                        ImageDecoder.decodeBitmap(source)
                    }
                } catch (_: Exception) {
                    Toast.makeText(
                        context,
                        if (strings.isRtl) "تعذر قراءة الصورة" else "Unable to load image",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    )

    val accountIdentityLabel = when {
        userEmail.isNotEmpty() -> userEmail
        verifiedPhoneNumber.isNotEmpty() -> verifiedPhoneNumber
        isGuestMode -> stringResource(R.string.profile_guest_badge)
        else -> ""
    }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            if (!isSetupMode) {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = colorScheme.surface,
                        titleContentColor = colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = { navHostController.popBackStack() },
                            modifier = Modifier.testTag("profile_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.back,
                                tint = colorScheme.primary
                            )
                        }
                    },
                    title = {
                        Text(
                            text = strings.profile,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        if (!isEditing) {
                            TextButton(
                                onClick = { isEditing = true },
                                modifier = Modifier.testTag("profile_edit_button")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.edit, color = colorScheme.primary)
                            }
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isSetupMode) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (strings.isRtl) "إعداد الملف الشخصي" else "Profile Setup",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground
                    )
                    Text(
                        text = if (strings.isRtl) {
                            "أدخل بياناتك للبدء في ديجيتال شات"
                        } else {
                            "Please provide your information to get started"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Hero Card
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        colorScheme.primaryContainer.copy(alpha = 0.35f),
                                        colorScheme.surface
                                    )
                                )
                            )
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(124.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(120.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, color = colorScheme.primary, shape = CircleShape)
                                    .clickable(enabled = isEditing || isSetupMode) {
                                        imagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .testTag("profile_avatar_picker")
                            ) {
                                when {
                                    bitmapImage != null -> Image(
                                        bitmap = bitmapImage!!.asImageBitmap(),
                                        contentDescription = strings.profile,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    profileImageUri != null -> Image(
                                        painter = rememberAsyncImagePainter(profileImageUri),
                                        contentDescription = strings.profile,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                    else -> Image(
                                        painter = painterResource(R.drawable.profile_placeholder),
                                        contentDescription = strings.profile,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            if (isEditing || isSetupMode) {
                                Surface(
                                    shape = CircleShape,
                                    color = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .align(Alignment.BottomEnd)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.CameraAlt,
                                            contentDescription = strings.photoVideo,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (name.isNotBlank() && !isSetupMode) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (accountIdentityLabel.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ) {
                                Text(
                                    text = accountIdentityLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (!isSetupMode && (name.isNotBlank() || accountIdentityLabel.isNotBlank())) {
                            val shareSummary = buildString {
                                if (name.isNotBlank()) append(name)
                                if (optionalPhone.isNotBlank()) append(" • $optionalPhone")
                                if (status.isNotBlank()) append("\n$status")
                            }.ifBlank { accountIdentityLabel }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                        cm?.setPrimaryClip(ClipData.newPlainText("digital_chat_profile", shareSummary))
                                        Toast.makeText(
                                            context,
                                            if (strings.isRtl) "تم نسخ بطاقة الملف" else "Profile copied",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.testTag("profile_copy_button")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.copy)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareSummary)
                                        }
                                        context.startActivity(Intent.createChooser(intent, strings.share))
                                    },
                                    modifier = Modifier.testTag("profile_share_button")
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.share)
                                }
                            }
                        }
                    }
                }

                // Quick Stats Row (non-setup mode)
                if (!isSetupMode && snapshot != null) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatItem(
                                count = snapshot.chats.size,
                                label = strings.navChats
                            )
                            ProfileStatItem(
                                count = snapshot.groups.size,
                                label = strings.filterGroups
                            )
                            ProfileStatItem(
                                count = snapshot.channels.size,
                                label = strings.channels
                            )
                            ProfileStatItem(
                                count = snapshot.contacts.size,
                                label = strings.contacts
                            )
                        }
                    }
                }

                // Editable Fields Card
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(if (strings.isRtl) "الاسم" else "Name") },
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, tint = colorScheme.primary) },
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
                            enabled = isEditing || isSetupMode,
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )

                        OutlinedTextField(
                            value = optionalPhone,
                            onValueChange = { optionalPhone = it },
                            label = { Text(stringResource(R.string.profile_phone_optional_label)) },
                            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null, tint = colorScheme.primary) },
                            modifier = Modifier.fillMaxWidth().testTag("profile_phone_input"),
                            enabled = (isEditing || isSetupMode) && verifiedPhoneNumber.isEmpty(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            shape = RoundedCornerShape(16.dp)
                        )

                        OutlinedTextField(
                            value = status,
                            onValueChange = { status = it },
                            label = { Text(if (isSetupMode) strings.bio else strings.bio) },
                            leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null, tint = colorScheme.primary) },
                            modifier = Modifier.fillMaxWidth().testTag("profile_status_input"),
                            enabled = isEditing || isSetupMode,
                            maxLines = 3,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }

                if (isEditing || isSetupMode) {
                    Button(
                        onClick = {
                            if (name.isNotBlank()) {
                                if (userid.isNotEmpty()) {
                                    phoneAuthViewModel.saveUserProfile(
                                        userId = userid,
                                        name = name,
                                        status = status,
                                        profileImage = bitmapImage,
                                        phoneNumber = optionalPhone,
                                        email = userEmail
                                    )
                                } else if (isGuestMode) {
                                    sharedPrefs.edit()
                                        .putString("guestName", name.trim())
                                        .putString("guestStatus", status.trim())
                                        .putString("guestPhone", optionalPhone.trim())
                                        .apply()
                                }
                                if (isSetupMode) {
                                    navHostController.navigate(Routes.HomeScreen.route) {
                                        popUpTo(Routes.UserProfileSetScreen.route) { inclusive = true }
                                    }
                                } else {
                                    isEditing = false
                                    Toast.makeText(
                                        context,
                                        if (strings.isRtl) "تم حفظ الملف الشخصي" else "Profile saved",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("profile_save_button"),
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colorScheme.primary,
                            contentColor = colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = if (isSetupMode) strings.confirm else strings.save,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun ProfileStatItem(count: Int, label: String) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

