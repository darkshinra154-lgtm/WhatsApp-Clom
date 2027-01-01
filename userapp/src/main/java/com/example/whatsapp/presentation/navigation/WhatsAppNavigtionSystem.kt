package com.example.whatsapp.presentation.navigation

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.whatsapp.presentation.admin.AdminDashboardScreen
import com.example.whatsapp.presentation.ai.AiChatScreen
import com.example.whatsapp.presentation.bots.BotChatScreen
import com.example.whatsapp.presentation.bots.BotManagerScreen
import com.example.whatsapp.presentation.broadcasts.BroadcastsScreen
import com.example.whatsapp.presentation.business.BusinessToolsScreen
import com.example.whatsapp.presentation.callscreen.ActiveCallScreen
import com.example.whatsapp.presentation.callscreen.CallScreen
import com.example.whatsapp.presentation.chatscreen.ChatScreen
import com.example.whatsapp.presentation.chatscreen.MediaVaultScreen
import com.example.whatsapp.presentation.chatscreen.StarredMessagesScreen
import com.example.whatsapp.presentation.communitiesscreen.CommunitiesScreen
import com.example.whatsapp.presentation.contacts.ContactsScreen
import com.example.whatsapp.presentation.events.EventsHubScreen
import com.example.whatsapp.presentation.groups.GroupInfoScreen
import com.example.whatsapp.presentation.homescreen.HomeScreen
import com.example.whatsapp.presentation.profile.userProfilesetScreen
import com.example.whatsapp.presentation.settings.AccountCenterSettingsScreen
import com.example.whatsapp.presentation.settings.AccountSettingsScreen
import com.example.whatsapp.presentation.settings.ChatsSettingsScreen
import com.example.whatsapp.presentation.settings.HelpSettingsScreen
import com.example.whatsapp.presentation.settings.InviteSettingsScreen
import com.example.whatsapp.presentation.settings.LanguagePickerScreen
import com.example.whatsapp.presentation.settings.LinkedDevicesScreen
import com.example.whatsapp.presentation.settings.NotificationsSettingsScreen
import com.example.whatsapp.presentation.settings.PrivacySettingsScreen
import com.example.whatsapp.presentation.settings.ServerConnectionScreen
import com.example.whatsapp.presentation.settings.SettingsScreen
import com.example.whatsapp.presentation.settings.StorageSettingsScreen
import com.example.whatsapp.presentation.splashscreen.SplashScreen
import com.example.whatsapp.presentation.updatescreen.ChannelFeedScreen
import com.example.whatsapp.presentation.updatescreen.UpdateScreen
import com.example.whatsapp.presentation.userregistrationscreen.UserRegistrationScreen
import com.example.whatsapp.presentation.viewmodels.BaseViewModel
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.presentation.welcomescreen.WelcomeScreen

@Composable
fun WhatsAppNavigationSystem(
    platformViewModel: PlatformViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    NavHost(startDestination = Routes.SplashScreen.route, navController = navController) {

        composable(Routes.SplashScreen.route) {
            SplashScreen(navController)
        }

        composable(Routes.WelcomeScreen.route) {
            WelcomeScreen(navController)
        }

        composable(Routes.UserRegistrationScreen.route) {
            UserRegistrationScreen(navController)
        }

        composable(Routes.HomeScreen.route) {
            val baseViewModel: BaseViewModel = hiltViewModel()
            HomeScreen(navController, baseViewModel, platformViewModel)
        }

        composable(Routes.UpdateScreen.route) {
            UpdateScreen(navController, platformViewModel)
        }

        composable(Routes.CommunitiesScreen.route) {
            CommunitiesScreen(navController, platformViewModel)
        }

        composable(Routes.CallScreen.route) {
            CallScreen(navController, platformViewModel)
        }

        composable(Routes.UserProfileSetScreen.route) {
            userProfilesetScreen(
                navHostController = navController,
                isSetupMode = true,
                platformViewModel = platformViewModel
            )
        }

        composable("${Routes.UserProfileSetScreen.route}/edit") {
            userProfilesetScreen(
                navHostController = navController,
                isSetupMode = false,
                platformViewModel = platformViewModel
            )
        }

        composable(Routes.SettingScreen.route) {
            SettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.LanguagePickerScreen.route) {
            LanguagePickerScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.StarredMessagesScreen.route) {
            StarredMessagesScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.ContactsScreen.route) {
            ContactsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.BroadcastsScreen.route) {
            BroadcastsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.BusinessToolsScreen.route) {
            BusinessToolsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.EventsHubScreen.route) {
            EventsHubScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.LinkedDevicesScreen.route) {
            LinkedDevicesScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.MediaVaultScreen.route) {
            MediaVaultScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.AdminDashboardScreen.route) {
            AdminDashboardScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.ServerConnectionScreen.route) {
            ServerConnectionScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.AccountSettingsScreen.route) {
            AccountSettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.PrivacySettingsScreen.route) {
            PrivacySettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.ChatsSettingsScreen.route) {
            ChatsSettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.NotificationsSettingsScreen.route) {
            NotificationsSettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.StorageSettingsScreen.route) {
            StorageSettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.HelpSettingsScreen.route) {
            HelpSettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.InviteSettingsScreen.route) {
            InviteSettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(Routes.AccountCenterSettingsScreen.route) {
            AccountCenterSettingsScreen(navHostController = navController, platformViewModel = platformViewModel)
        }

        composable(
            route = Routes.ChatScreen.ROUTE_WITH_ARG,
            arguments = listOf(
                navArgument("phoneNumber") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val raw = backStackEntry.arguments?.getString("phoneNumber") ?: ""
            val phoneNumber = Uri.decode(raw)
            val baseViewModel: BaseViewModel = hiltViewModel()
            ChatScreen(phoneNumber, navController, baseViewModel, platformViewModel)
        }

        composable(
            route = Routes.GroupInfoScreen.ROUTE_WITH_ARG,
            arguments = listOf(
                navArgument("groupId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val groupId = Uri.decode(backStackEntry.arguments?.getString("groupId") ?: "")
            GroupInfoScreen(groupId, navController, platformViewModel)
        }

        composable(
            route = Routes.ChannelFeedScreen.ROUTE_WITH_ARG,
            arguments = listOf(
                navArgument("channelId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val channelId = Uri.decode(backStackEntry.arguments?.getString("channelId") ?: "")
            ChannelFeedScreen(channelId, navController, platformViewModel)
        }

        composable(
            route = Routes.ActiveCallScreen.ROUTE_WITH_ARG,
            arguments = listOf(
                navArgument("contactName") { type = NavType.StringType },
                navArgument("isVideo") { type = NavType.BoolType }
            )
        ) { backStackEntry ->
            val contactName = Uri.decode(backStackEntry.arguments?.getString("contactName") ?: "")
            val isVideo = backStackEntry.arguments?.getBoolean("isVideo") ?: false
            ActiveCallScreen(contactName, isVideo, navController, platformViewModel)
        }

        composable(Routes.AiChatScreen.route) {
            AiChatScreen(navController)
        }

        composable(Routes.BotManagerScreen.route) {
            BotManagerScreen(navController, platformViewModel)
        }

        composable(
            route = Routes.BotChatScreen.ROUTE_WITH_ARG,
            arguments = listOf(
                navArgument("botId") { type = NavType.StringType },
                navArgument("botName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val botId = Uri.decode(backStackEntry.arguments?.getString("botId") ?: "")
            val botName = Uri.decode(backStackEntry.arguments?.getString("botName") ?: "Bot")
            BotChatScreen(botId, botName, navController, platformViewModel)
        }
    }
}