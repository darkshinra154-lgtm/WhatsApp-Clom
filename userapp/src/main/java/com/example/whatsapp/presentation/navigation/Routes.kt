package com.example.whatsapp.presentation.navigation

import android.net.Uri

sealed class Routes(val route: String) {
    data object SplashScreen : Routes("splash_screen")
    data object WelcomeScreen : Routes("welcome_screen")
    data object UserRegistrationScreen : Routes("user_registration_screen")
    data object HomeScreen : Routes("home_screen")
    data object UpdateScreen : Routes("update_screen")
    data object CommunitiesScreen : Routes("communities_screen")
    data object CallScreen : Routes("call_screen")

    data object UserProfileSetScreen : Routes("user_profile_screen")

    data object SettingScreen : Routes("setting_screen")
    data object LanguagePickerScreen : Routes("language_picker_screen")
    data object StarredMessagesScreen : Routes("starred_messages_screen")
    data object ContactsScreen : Routes("contacts_screen")
    data object BroadcastsScreen : Routes("broadcasts_screen")
    data object BusinessToolsScreen : Routes("business_tools_screen")
    data object EventsHubScreen : Routes("events_hub_screen")
    data object LinkedDevicesScreen : Routes("linked_devices_screen")
    data object MediaVaultScreen : Routes("media_vault_screen")
    data object AdminDashboardScreen : Routes("admin_dashboard_screen")
    data object ServerConnectionScreen : Routes("server_connection_screen")

    data object AccountSettingsScreen : Routes("account_settings_screen")
    data object PrivacySettingsScreen : Routes("privacy_settings_screen")
    data object ChatsSettingsScreen : Routes("chats_settings_screen")
    data object NotificationsSettingsScreen : Routes("notifications_settings_screen")
    data object StorageSettingsScreen : Routes("storage_settings_screen")
    data object HelpSettingsScreen : Routes("help_settings_screen")
    data object InviteSettingsScreen : Routes("invite_settings_screen")
    data object AccountCenterSettingsScreen : Routes("account_center_settings_screen")

    data object ChatScreen : Routes("chat_screen") {
        const val ROUTE_WITH_ARG = "chat_screen/{phoneNumber}"
        fun createRoute(phoneNumber: String) = "chat_screen/${Uri.encode(phoneNumber)}"
    }

    data object GroupInfoScreen : Routes("group_info_screen") {
        const val ROUTE_WITH_ARG = "group_info_screen/{groupId}"
        fun createRoute(groupId: String) = "group_info_screen/${Uri.encode(groupId)}"
    }

    data object ChannelFeedScreen : Routes("channel_feed_screen") {
        const val ROUTE_WITH_ARG = "channel_feed_screen/{channelId}"
        fun createRoute(channelId: String) = "channel_feed_screen/${Uri.encode(channelId)}"
    }

    data object ActiveCallScreen : Routes("active_call_screen") {
        const val ROUTE_WITH_ARG = "active_call_screen/{contactName}/{isVideo}"
        fun createRoute(contactName: String, isVideo: Boolean) =
            "active_call_screen/${Uri.encode(contactName)}/$isVideo"
    }

    data object AiChatScreen : Routes("ai_chat_screen")
    data object BotManagerScreen : Routes("bot_manager_screen")
    data object BotChatScreen : Routes("bot_chat_screen") {
        const val ROUTE_WITH_ARG = "bot_chat_screen/{botId}/{botName}"
        fun createRoute(botId: String, botName: String) =
            "bot_chat_screen/${Uri.encode(botId)}/${Uri.encode(botName)}"
    }
}