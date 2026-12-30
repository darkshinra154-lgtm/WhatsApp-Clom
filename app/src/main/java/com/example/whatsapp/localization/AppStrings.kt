package com.example.whatsapp.localization

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Map-backed localization container so the class constructor stays at 3 parameters
 * instead of exceeding the JVM/ART 255-parameter bytecode limit (which caused ClassFormatError).
 * All existing property accessors remain unchanged for callers across the app.
 */
class AppStrings(
    val languageCode: String = "en",
    val isRtl: Boolean = false,
    private val overrides: Map<String, String> = emptyMap()
) {
    private fun s(key: String, default: String): String = overrides[key] ?: default

    // Nav
    val navChats: String get() = s("navChats", "Chats")
    val navUpdates: String get() = s("navUpdates", "Updates")
    val navCommunities: String get() = s("navCommunities", "Communities")
    val navCalls: String get() = s("navCalls", "Calls")

    // Common
    val search: String get() = s("search", "Search")
    val cancel: String get() = s("cancel", "Cancel")
    val save: String get() = s("save", "Save")
    val delete: String get() = s("delete", "Delete")
    val create: String get() = s("create", "Create")
    val send: String get() = s("send", "Send")
    val close: String get() = s("close", "Close")
    val back: String get() = s("back", "Back")
    val edit: String get() = s("edit", "Edit")
    val copy: String get() = s("copy", "Copy")
    val share: String get() = s("share", "Share")
    val done: String get() = s("done", "Done")
    val confirm: String get() = s("confirm", "Confirm")
    val retry: String get() = s("retry", "Retry")
    val optional: String get() = s("optional", "Optional")
    val enabled: String get() = s("enabled", "Enabled")
    val disabled: String get() = s("disabled", "Disabled")
    val today: String get() = s("today", "Today")
    val yesterday: String get() = s("yesterday", "Yesterday")
    val online: String get() = s("online", "Online")
    val typing: String get() = s("typing", "typing...")
    val copied: String get() = s("copied", "Copied")
    val all: String get() = s("all", "All")
    val settings: String get() = s("settings", "Settings")
    val profile: String get() = s("profile", "Profile")
    val logout: String get() = s("logout", "Logout")
    val moreOptions: String get() = s("moreOptions", "More options")

    // Filters & Home
    val filterAll: String get() = s("filterAll", "All")
    val filterUnread: String get() = s("filterUnread", "Unread")
    val filterFavorites: String get() = s("filterFavorites", "Favorites")
    val filterGroups: String get() = s("filterGroups", "Groups")
    val filterArchived: String get() = s("filterArchived", "Archived")
    val filterLocked: String get() = s("filterLocked", "Locked")
    val newChat: String get() = s("newChat", "New Chat")
    val newGroup: String get() = s("newGroup", "New Group")
    val starredMessages: String get() = s("starredMessages", "Starred Messages")
    val noChatsFound: String get() = s("noChatsFound", "No chats match your filter yet")
    val pinChat: String get() = s("pinChat", "Pin chat")
    val unpinChat: String get() = s("unpinChat", "Unpin chat")
    val archiveChat: String get() = s("archiveChat", "Archive")
    val unarchiveChat: String get() = s("unarchiveChat", "Unarchive")
    val muteChat: String get() = s("muteChat", "Mute notifications")
    val unmuteChat: String get() = s("unmuteChat", "Unmute notifications")
    val favoriteChat: String get() = s("favoriteChat", "Add to Favorites")
    val unfavoriteChat: String get() = s("unfavoriteChat", "Remove from Favorites")
    val markUnread: String get() = s("markUnread", "Mark as unread")
    val markRead: String get() = s("markRead", "Mark as read")
    val lockChat: String get() = s("lockChat", "Lock chat")
    val unlockChat: String get() = s("unlockChat", "Unlock chat")
    val clearChat: String get() = s("clearChat", "Clear messages")
    val deleteChat: String get() = s("deleteChat", "Delete chat")
    val enterPinPrompt: String get() = s("enterPinPrompt", "Enter 4-digit PIN")
    val wrongPin: String get() = s("wrongPin", "Incorrect PIN")
    val askAi: String get() = s("askAi", "AI Assistant")

    // Chat
    val messageHint: String get() = s("messageHint", "Message")
    val securityNotice: String get() = s("securityNotice", "Privacy notice: Standard chats sync via Firebase Realtime Database and local cache. End-to-end encryption requires a dedicated key-exchange protocol.")
    val reply: String get() = s("reply", "Reply")
    val react: String get() = s("react", "React")
    val forward: String get() = s("forward", "Forward")
    val pinMessage: String get() = s("pinMessage", "Pin")
    val unpinMessage: String get() = s("unpinMessage", "Unpin")
    val starMessage: String get() = s("starMessage", "Star")
    val unstarMessage: String get() = s("unstarMessage", "Unstar")
    val translate: String get() = s("translate", "Translate")
    val hideTranslation: String get() = s("hideTranslation", "Hide translation")
    val translating: String get() = s("translating", "Translating...")
    val deleteForMe: String get() = s("deleteForMe", "Delete for me")
    val deleteForEveryone: String get() = s("deleteForEveryone", "Delete for everyone")
    val messageDeleted: String get() = s("messageDeleted", "This message was deleted")
    val edited: String get() = s("edited", "Edited")
    val forwarded: String get() = s("forwarded", "Forwarded")
    val pinnedMessage: String get() = s("pinnedMessage", "Pinned message")
    val report: String get() = s("report", "Report")
    val summarizeChat: String get() = s("summarizeChat", "Summarize chat")
    val autoTranslate: String get() = s("autoTranslate", "Auto-translate")
    val poll: String get() = s("poll", "Poll")
    val event: String get() = s("event", "Event")
    val document: String get() = s("document", "Document")
    val photoVideo: String get() = s("photoVideo", "Photo / Video")
    val voiceNote: String get() = s("voiceNote", "Voice note")
    val recording: String get() = s("recording", "Recording")
    val createPoll: String get() = s("createPoll", "Create Poll")
    val pollQuestion: String get() = s("pollQuestion", "Question")
    val pollOptionHint: String get() = s("pollOptionHint", "Option")
    val addOption: String get() = s("addOption", "Add option")
    val votes: String get() = s("votes", "votes")
    val createEvent: String get() = s("createEvent", "Create Event")
    val eventTitle: String get() = s("eventTitle", "Event title")
    val eventDate: String get() = s("eventDate", "Date & time")
    val eventLocation: String get() = s("eventLocation", "Location or link")
    val going: String get() = s("going", "Going")
    val maybe: String get() = s("maybe", "Maybe")
    val decline: String get() = s("decline", "Decline")
    val forwardTo: String get() = s("forwardTo", "Forward message to")
    val searchInChat: String get() = s("searchInChat", "Search in chat...")
    val noMessagesYet: String get() = s("noMessagesYet", "Start the conversation by sending a message")
    val translateErrorNoKey: String get() = s("translateErrorNoKey", "Live translation uses Gemini via Firebase AI Logic. Check your connection and try again.")

    // Groups
    val groupInfo: String get() = s("groupInfo", "Group Info")
    val groupName: String get() = s("groupName", "Group name")
    val groupDescription: String get() = s("groupDescription", "Group description")
    val members: String get() = s("members", "Members")
    val inviteLink: String get() = s("inviteLink", "Invite link")
    val regenerateLink: String get() = s("regenerateLink", "Reset link")
    val groupPermissions: String get() = s("groupPermissions", "Group Permissions")
    val permSendMessages: String get() = s("permSendMessages", "Members can send messages")
    val permEditInfo: String get() = s("permEditInfo", "Members can edit group info")
    val permAddMembers: String get() = s("permAddMembers", "Members can add members")
    val permCreatePolls: String get() = s("permCreatePolls", "Members can create polls & events")
    val permPinMessages: String get() = s("permPinMessages", "Members can pin messages")
    val permissionDeniedMsg: String get() = s("permissionDeniedMsg", "Only group admins can send messages in this group.")
    val roleOwner: String get() = s("roleOwner", "Owner")
    val roleAdmin: String get() = s("roleAdmin", "Admin")
    val roleModerator: String get() = s("roleModerator", "Moderator")
    val roleMember: String get() = s("roleMember", "Member")

    // Updates: Status & Channels
    val status: String get() = s("status", "Status")
    val myStatus: String get() = s("myStatus", "My Status")
    val tapToAddStatus: String get() = s("tapToAddStatus", "Tap to add a status update (24h)")
    val addTextStatus: String get() = s("addTextStatus", "Text Status")
    val addPhotoStatus: String get() = s("addPhotoStatus", "Photo Status")
    val statusPlaceholder: String get() = s("statusPlaceholder", "What's on your mind?")
    val statusAudience: String get() = s("statusAudience", "Who can see")
    val audienceContacts: String get() = s("audienceContacts", "My contacts")
    val audienceExcept: String get() = s("audienceExcept", "Contacts except...")
    val audienceOnly: String get() = s("audienceOnly", "Only share with...")
    val views: String get() = s("views", "views")
    val channels: String get() = s("channels", "Channels")
    val findChannels: String get() = s("findChannels", "Discover Channels")
    val createChannel: String get() = s("createChannel", "Create Channel")
    val channelName: String get() = s("channelName", "Channel name")
    val channelDescription: String get() = s("channelDescription", "Description")
    val follow: String get() = s("follow", "Follow")
    val following: String get() = s("following", "Following")
    val followers: String get() = s("followers", "followers")
    val publishPost: String get() = s("publishPost", "Publish post")
    val postPlaceholder: String get() = s("postPlaceholder", "Share an update with followers...")

    // Communities
    val communitiesTitle: String get() = s("communitiesTitle", "Communities")
    val startCommunity: String get() = s("startCommunity", "Start a new community")
    val communityName: String get() = s("communityName", "Community name")
    val communityDescription: String get() = s("communityDescription", "Community description")
    val announcements: String get() = s("announcements", "Announcements")
    val subgroups: String get() = s("subgroups", "Groups")
    val popularCommunities: String get() = s("popularCommunities", "Active Communities")
    val addSubgroup: String get() = s("addSubgroup", "Add Group")

    // Calls
    val favorites: String get() = s("favorites", "Favorites")
    val createCallLink: String get() = s("createCallLink", "Create call link")
    val startNewCall: String get() = s("startNewCall", "Start a new Call")
    val recentCalls: String get() = s("recentCalls", "Recent Calls")
    val missedCalls: String get() = s("missedCalls", "Missed")
    val voiceCall: String get() = s("voiceCall", "Voice Call")
    val videoCall: String get() = s("videoCall", "Video Call")
    val callEnded: String get() = s("callEnded", "Call ended")
    val webrtcNotice: String get() = s("webrtcNotice", "Live preview mode — real two-device audio/video streaming requires an external WebRTC signaling server.")
    val mute: String get() = s("mute", "Mute")
    val speaker: String get() = s("speaker", "Speaker")
    val camera: String get() = s("camera", "Camera")
    val endCall: String get() = s("endCall", "End")
    val clearCallLog: String get() = s("clearCallLog", "Clear call log")

    // Settings
    val account: String get() = s("account", "Account")
    val privacy: String get() = s("privacy", "Privacy")
    val chatsSettings: String get() = s("chatsSettings", "Chats")
    val notifications: String get() = s("notifications", "Notifications")
    val storageAndData: String get() = s("storageAndData", "Storage and Data")
    val language: String get() = s("language", "App Language")
    val translationLanguage: String get() = s("translationLanguage", "Message Translation Language")
    val helpAndSupport: String get() = s("helpAndSupport", "Help & Support")
    val inviteFriend: String get() = s("inviteFriend", "Invite a Friend")
    val accountCenter: String get() = s("accountCenter", "Account Center")
    val theme: String get() = s("theme", "Theme")
    val themeLight: String get() = s("themeLight", "Light Mode")
    val themeDark: String get() = s("themeDark", "Dark Mode")
    val themeSystem: String get() = s("themeSystem", "System Default")
    val wallpaper: String get() = s("wallpaper", "Chat Wallpaper")
    val fontSize: String get() = s("fontSize", "Font Size")
    val fontSmall: String get() = s("fontSmall", "Small")
    val fontNormal: String get() = s("fontNormal", "Normal")
    val fontLarge: String get() = s("fontLarge", "Large")
    val twoStepPin: String get() = s("twoStepPin", "Two-step PIN lock")
    val blockedContacts: String get() = s("blockedContacts", "Blocked contacts")
    val noBlockedContacts: String get() = s("noBlockedContacts", "No blocked contacts")
    val readReceipts: String get() = s("readReceipts", "Read receipts")
    val silenceUnknown: String get() = s("silenceUnknown", "Silence unknown callers")
    val backupNow: String get() = s("backupNow", "Export backup snapshot")
    val clearCache: String get() = s("clearCache", "Clear local cache")
    val cacheCleared: String get() = s("cacheCleared", "Cache cleared")
    val backupExported: String get() = s("backupExported", "Backup snapshot saved")
    val searchLanguages: String get() = s("searchLanguages", "Search 40+ world languages...")
    val rtlLabel: String get() = s("rtlLabel", "RTL")
    val guestMode: String get() = s("guestMode", "Guest Mode")

    // Contacts
    val contacts: String get() = s("contacts", "Contacts")
    val addContact: String get() = s("addContact", "Add Contact")
    val username: String get() = s("username", "Username")
    val phoneNumber: String get() = s("phoneNumber", "Phone number")
    val bio: String get() = s("bio", "About")

    // Broadcasts
    val broadcasts: String get() = s("broadcasts", "Broadcast Lists")
    val newBroadcast: String get() = s("newBroadcast", "New Broadcast")
    val broadcastName: String get() = s("broadcastName", "List name")
    val recipients: String get() = s("recipients", "recipients")
    val sendBroadcast: String get() = s("sendBroadcast", "Send Broadcast")
    val broadcastSent: String get() = s("broadcastSent", "Broadcast delivered to recipients")

    // Business Suite
    val businessTools: String get() = s("businessTools", "Business Tools")
    val businessProfile: String get() = s("businessProfile", "Business Profile")
    val catalog: String get() = s("catalog", "Catalog")
    val addProduct: String get() = s("addProduct", "Add Product")
    val productName: String get() = s("productName", "Product name")
    val price: String get() = s("price", "Price")
    val sku: String get() = s("sku", "SKU")
    val category: String get() = s("category", "Category")
    val available: String get() = s("available", "Available")
    val outOfStock: String get() = s("outOfStock", "Out of stock")
    val cart: String get() = s("cart", "Cart")
    val addToCart: String get() = s("addToCart", "Add to Cart")
    val placeOrder: String get() = s("placeOrder", "Place Order")
    val orders: String get() = s("orders", "Orders")
    val discount: String get() = s("discount", "Discount %")
    val shipping: String get() = s("shipping", "Shipping")
    val total: String get() = s("total", "Total")
    val quickReplies: String get() = s("quickReplies", "Quick Replies")
    val addQuickReply: String get() = s("addQuickReply", "Add Quick Reply")
    val shortcut: String get() = s("shortcut", "Shortcut (e.g. /thanks)")
    val greetingMessage: String get() = s("greetingMessage", "Greeting Message")
    val awayMessage: String get() = s("awayMessage", "Away Message")
    val labels: String get() = s("labels", "Customer Labels")
    val addLabel: String get() = s("addLabel", "Add Label")

    // Linked Devices & Media & Events
    val linkedDevices: String get() = s("linkedDevices", "Linked Devices")
    val linkNewDevice: String get() = s("linkNewDevice", "Link a Device")
    val revokeAllDevices: String get() = s("revokeAllDevices", "Log out all other devices")
    val activeSession: String get() = s("activeSession", "Active")
    val revokedSession: String get() = s("revokedSession", "Revoked")
    val mediaVault: String get() = s("mediaVault", "Media, Docs & Links")
    val links: String get() = s("links", "Links")
    val eventsHub: String get() = s("eventsHub", "Events Hub")
    val addToCalendar: String get() = s("addToCalendar", "Add to Calendar")
    val viewOnce: String get() = s("viewOnce", "View once")
    val opened: String get() = s("opened", "Opened")
    val tapToViewOnce: String get() = s("tapToViewOnce", "Tap to open (1x view)")
    val stickers: String get() = s("stickers", "Stickers")
    val location: String get() = s("location", "Location")
    val contactCard: String get() = s("contactCard", "Contact")
    val exportChat: String get() = s("exportChat", "Export chat")
    val workingHours: String get() = s("workingHours", "Working Hours")
    val address: String get() = s("address", "Address")
    val website: String get() = s("website", "Website")

    // Admin Dashboard
    val adminDashboard: String get() = s("adminDashboard", "Owner & Admin Dashboard")
    val analytics: String get() = s("analytics", "Analytics")
    val reportsQueue: String get() = s("reportsQueue", "Reports Queue")
    val auditLog: String get() = s("auditLog", "Audit Log")
    val maintenanceMode: String get() = s("maintenanceMode", "Maintenance Mode")
    val resolve: String get() = s("resolve", "Resolve")
    val dismiss: String get() = s("dismiss", "Dismiss")
    val noReports: String get() = s("noReports", "No reports in queue")
    val emptyCart: String get() = s("emptyCart", "Your cart is empty")
    val sendProduct: String get() = s("sendProduct", "Send Product")
}

private val arabicOverrides: Map<String, String> = mapOf(
    "navChats" to "الدردشات",
    "navUpdates" to "التحديثات",
    "navCommunities" to "المجتمعات",
    "navCalls" to "المكالمات",
    "search" to "بحث",
    "cancel" to "إلغاء",
    "save" to "حفظ",
    "delete" to "حذف",
    "create" to "إنشاء",
    "send" to "إرسال",
    "close" to "إغلاق",
    "back" to "رجوع",
    "edit" to "تعديل",
    "copy" to "نسخ",
    "share" to "مشاركة",
    "done" to "تم",
    "confirm" to "تأكيد",
    "retry" to "إعادة المحاولة",
    "optional" to "اختياري",
    "enabled" to "مفعّل",
    "disabled" to "معطّل",
    "today" to "اليوم",
    "yesterday" to "أمس",
    "online" to "متصل الآن",
    "typing" to "يكتب الآن...",
    "copied" to "تم النسخ",
    "all" to "الكل",
    "settings" to "الإعدادات",
    "profile" to "الملف الشخصي",
    "logout" to "تسجيل الخروج",
    "moreOptions" to "خيارات إضافية",
    "filterAll" to "الكل",
    "filterUnread" to "غير مقروءة",
    "filterFavorites" to "المفضلة",
    "filterGroups" to "المجموعات",
    "filterArchived" to "المؤرشفة",
    "filterLocked" to "المقفلة",
    "newChat" to "محادثة جديدة",
    "newGroup" to "مجموعة جديدة",
    "starredMessages" to "الرسائل المميزة",
    "noChatsFound" to "لا توجد محادثات مطابقة للتصفية",
    "pinChat" to "تثبيت المحادثة",
    "unpinChat" to "إلغاء التثبيت",
    "archiveChat" to "أرشفة",
    "unarchiveChat" to "إلغاء الأرشفة",
    "muteChat" to "كتم الإشعارات",
    "unmuteChat" to "إلغاء الكتم",
    "favoriteChat" to "إضافة للمفضلة",
    "unfavoriteChat" to "إزالة من المفضلة",
    "markUnread" to "تحديد كغير مقروءة",
    "markRead" to "تحديد كمقروءة",
    "lockChat" to "قفل المحادثة",
    "unlockChat" to "فتح قفل المحادثة",
    "clearChat" to "مسح الرسائل",
    "deleteChat" to "حذف المحادثة",
    "enterPinPrompt" to "أدخل رمز PIN المكوّن من 4 أرقام",
    "wrongPin" to "رمز PIN غير صحيح",
    "askAi" to "المساعد الذكي",
    "messageHint" to "اكتب رسالة...",
    "securityNotice" to "ملاحظة خصوصية: تتم مزامنة المحادثات عبر Firebase Realtime Database والذاكرة المحلية. التشفير التام من طرف إلى طرف يتطلب بروتوكول تبادل مفاتيح مخصص.",
    "reply" to "رد",
    "react" to "تفاعل",
    "forward" to "إعادة توجيه",
    "pinMessage" to "تثبيت",
    "unpinMessage" to "إلغاء التثبيت",
    "starMessage" to "تمييز بنجمة",
    "unstarMessage" to "إزالة النجمة",
    "translate" to "ترجمة",
    "hideTranslation" to "إخفاء الترجمة",
    "translating" to "جارٍ الترجمة...",
    "deleteForMe" to "حذف لدي فقط",
    "deleteForEveryone" to "حذف لدى الجميع",
    "messageDeleted" to "تم حذف هذه الرسالة",
    "edited" to "معدّلة",
    "forwarded" to "محوّلة",
    "pinnedMessage" to "رسالة مثبتة",
    "report" to "إبلاغ",
    "summarizeChat" to "تلخيص المحادثة",
    "autoTranslate" to "ترجمة تلقائية",
    "poll" to "استطلاع",
    "event" to "حدث",
    "document" to "مستند",
    "photoVideo" to "صورة / فيديو",
    "voiceNote" to "رسالة صوتية",
    "recording" to "جارٍ التسجيل",
    "createPoll" to "إنشاء استطلاع",
    "pollQuestion" to "سؤال الاستطلاع",
    "pollOptionHint" to "خيار",
    "addOption" to "إضافة خيار",
    "votes" to "أصوات",
    "createEvent" to "إنشاء حدث",
    "eventTitle" to "عنوان الحدث",
    "eventDate" to "التاريخ والوقت",
    "eventLocation" to "المكان أو الرابط",
    "going" to "سأحضر",
    "maybe" to "ربما",
    "decline" to "أعتذر",
    "forwardTo" to "إعادة التوجيه إلى",
    "searchInChat" to "بحث داخل المحادثة...",
    "noMessagesYet" to "ابدأ المحادثة بإرسال رسالة",
    "translateErrorNoKey" to "تعمل الترجمة الفورية عبر Gemini و Firebase AI Logic. تحقق من الاتصال وحاول مجدداً.",
    "groupInfo" to "معلومات المجموعة",
    "groupName" to "اسم المجموعة",
    "groupDescription" to "وصف المجموعة",
    "members" to "الأعضاء",
    "inviteLink" to "رابط الدعوة",
    "regenerateLink" to "تجديد الرابط",
    "groupPermissions" to "صلاحيات المجموعة",
    "permSendMessages" to "السماح للأعضاء بإرسال الرسائل",
    "permEditInfo" to "السماح للأعضاء بتعديل معلومات المجموعة",
    "permAddMembers" to "السماح للأعضاء بإضافة أعضاء",
    "permCreatePolls" to "السماح بإنشاء الاستطلاعات والأحداث",
    "permPinMessages" to "السماح بتثبيت الرسائل",
    "permissionDeniedMsg" to "المشرفون فقط يمكنهم إرسال الرسائل في هذه المجموعة.",
    "roleOwner" to "المالك",
    "roleAdmin" to "مدير",
    "roleModerator" to "مشرف",
    "roleMember" to "عضو",
    "status" to "الحالة",
    "myStatus" to "حالتي",
    "tapToAddStatus" to "اضغط لإضافة حالة يومية (24 ساعة)",
    "addTextStatus" to "حالة نصية",
    "addPhotoStatus" to "حالة صورة",
    "statusPlaceholder" to "بماذا تفكر اليوم؟",
    "statusAudience" to "من يستطيع المشاهدة",
    "audienceContacts" to "جهات اتصالي",
    "audienceExcept" to "باستثناء أشخاص...",
    "audienceOnly" to "مشاركة مع محددين فقط...",
    "views" to "مشاهدات",
    "channels" to "القنوات",
    "findChannels" to "استكشاف القنوات",
    "createChannel" to "إنشاء قناة",
    "channelName" to "اسم القناة",
    "channelDescription" to "وصف القناة",
    "follow" to "متابعة",
    "following" to "تتابع",
    "followers" to "متابع",
    "publishPost" to "نشر تحديث",
    "postPlaceholder" to "شارك تحديثًا مع المتابعين...",
    "communitiesTitle" to "المجتمعات",
    "startCommunity" to "إنشاء مجتمع جديد",
    "communityName" to "اسم المجتمع",
    "communityDescription" to "وصف المجتمع",
    "announcements" to "الإعلانات",
    "subgroups" to "المجموعات الفرعية",
    "popularCommunities" to "المجتمعات النشطة",
    "addSubgroup" to "إضافة مجموعة",
    "favorites" to "المفضلة",
    "createCallLink" to "إنشاء رابط مكالمة",
    "startNewCall" to "بدء مكالمة جديدة",
    "recentCalls" to "المكالمات الأخيرة",
    "missedCalls" to "الفائتة",
    "voiceCall" to "مكالمة صوتية",
    "videoCall" to "مكالمة فيديو",
    "callEnded" to "انتهت المكالمة",
    "webrtcNotice" to "معاينة تفاعلية — البث الحي للصوت والفيديو بين جهازين يتطلب خادم إشارات WebRTC خارجيًا.",
    "mute" to "كتم",
    "speaker" to "مكبر الصوت",
    "camera" to "الكاميرا",
    "endCall" to "إنهاء",
    "clearCallLog" to "مسح سجل المكالمات",
    "account" to "الحساب",
    "privacy" to "الخصوصية",
    "chatsSettings" to "الدردشات",
    "notifications" to "الإشعارات",
    "storageAndData" to "التخزين والبيانات",
    "language" to "لغة التطبيق",
    "translationLanguage" to "لغة ترجمة الرسائل",
    "helpAndSupport" to "المساعدة والدعم",
    "inviteFriend" to "دعوة صديق",
    "accountCenter" to "مركز الحساب",
    "theme" to "المظهر",
    "themeLight" to "الوضع الفاتح",
    "themeDark" to "الوضع الداكن",
    "themeSystem" to "افتراضي النظام",
    "wallpaper" to "خلفية المحادثة",
    "fontSize" to "حجم الخط",
    "fontSmall" to "صغير",
    "fontNormal" to "عادي",
    "fontLarge" to "كبير",
    "twoStepPin" to "قفل التحقق بخطوتين (PIN)",
    "blockedContacts" to "جهات الاتصال المحظورة",
    "noBlockedContacts" to "لا توجد جهات اتصال محظورة",
    "readReceipts" to "إيصالات القراءة",
    "silenceUnknown" to "كتم المتصلين المجهولين",
    "backupNow" to "تصدير نسخة احتياطية",
    "clearCache" to "مسح الذاكرة المؤقتة",
    "cacheCleared" to "تم مسح الذاكرة المؤقتة",
    "backupExported" to "تم حفظ النسخة الاحتياطية محليًا",
    "searchLanguages" to "ابحث بين أكثر من 40 لغة عالمية...",
    "rtlLabel" to "من اليمين لليسار",
    "guestMode" to "وضع الضيف",
    "contacts" to "جهات الاتصال",
    "addContact" to "إضافة جهة اتصال",
    "username" to "اسم المستخدم",
    "phoneNumber" to "رقم الهاتف",
    "bio" to "النبذة",
    "broadcasts" to "قوائم البث",
    "newBroadcast" to "بث جديد",
    "broadcastName" to "اسم القائمة",
    "recipients" to "مستلم",
    "sendBroadcast" to "إرسال البث",
    "broadcastSent" to "تم إرسال البث للمحادثات الفردية",
    "businessTools" to "أدوات الأعمال",
    "businessProfile" to "ملف العمل",
    "catalog" to "الكتالوج",
    "addProduct" to "إضافة منتج",
    "productName" to "اسم المنتج",
    "price" to "السعر",
    "sku" to "رمز SKU",
    "category" to "التصنيف",
    "available" to "متوفر",
    "outOfStock" to "غير متوفر",
    "cart" to "السلة",
    "addToCart" to "أضف للسلة",
    "placeOrder" to "إرسال الطلب",
    "orders" to "الطلبات",
    "discount" to "الخصم %",
    "shipping" to "الشحن",
    "total" to "الإجمالي",
    "quickReplies" to "الردود السريعة",
    "addQuickReply" to "إضافة رد سريع",
    "shortcut" to "الاختصار (مثل /thanks)",
    "greetingMessage" to "رسالة الترحيب",
    "awayMessage" to "رسالة عدم التوفر",
    "labels" to "تصنيفات العملاء",
    "addLabel" to "إضافة تصنيف",
    "linkedDevices" to "الأجهزة المرتبطة",
    "linkNewDevice" to "ربط جهاز جديد",
    "revokeAllDevices" to "تسجيل الخروج من جميع الأجهزة الأخرى",
    "activeSession" to "نشط",
    "revokedSession" to "ملغى",
    "mediaVault" to "الوسائط والملفات والروابط",
    "links" to "الروابط",
    "eventsHub" to "مركز الأحداث",
    "addToCalendar" to "إضافة للتقويم",
    "viewOnce" to "عرض لمرة واحدة",
    "opened" to "تم الفتح",
    "tapToViewOnce" to "اضغط للعرض مرة واحدة",
    "stickers" to "الملصقات",
    "location" to "الموقع",
    "contactCard" to "جهة اتصال",
    "exportChat" to "تصدير المحادثة",
    "workingHours" to "ساعات العمل",
    "address" to "العنوان",
    "website" to "الموقع الإلكتروني",
    "adminDashboard" to "لوحة المالك والإدارة",
    "analytics" to "الإحصائيات",
    "reportsQueue" to "قائمة البلاغات",
    "auditLog" to "سجل التدقيق",
    "maintenanceMode" to "وضع الصيانة",
    "resolve" to "تم الحل",
    "dismiss" to "رفض",
    "noReports" to "لا توجد بلاغات حاليًا",
    "emptyCart" to "سلة التسوق فارغة",
    "sendProduct" to "إرسال منتج"
)

private val languageOverridesMap: Map<String, Map<String, String>> = mapOf(
    "ar" to arabicOverrides,
    "fr" to mapOf(
        "navChats" to "Discussions", "navUpdates" to "Actus", "navCommunities" to "Communautés", "navCalls" to "Appels",
        "search" to "Rechercher", "cancel" to "Annuler", "save" to "Enregistrer", "delete" to "Supprimer",
        "create" to "Créer", "send" to "Envoyer", "close" to "Fermer", "back" to "Retour", "edit" to "Modifier",
        "settings" to "Paramètres", "profile" to "Profil", "logout" to "Déconnexion", "messageHint" to "Message",
        "reply" to "Répondre", "translate" to "Traduire", "language" to "Langue de l'app",
        "filterAll" to "Toutes", "filterUnread" to "Non lues", "filterFavorites" to "Favoris", "filterGroups" to "Groupes",
        "filterArchived" to "Archivées", "status" to "Statut", "channels" to "Chaînes", "follow" to "Suivre",
        "following" to "Abonné", "communitiesTitle" to "Communautés", "recentCalls" to "Appels récents",
        "theme" to "Thème", "privacy" to "Confidentialité", "account" to "Compte", "notifications" to "Notifications",
        "storageAndData" to "Stockage et données", "searchLanguages" to "Rechercher 40+ langues..."
    ),
    "es" to mapOf(
        "navChats" to "Chats", "navUpdates" to "Novedades", "navCommunities" to "Comunidades", "navCalls" to "Llamadas",
        "search" to "Buscar", "cancel" to "Cancelar", "save" to "Guardar", "delete" to "Eliminar",
        "create" to "Crear", "send" to "Enviar", "close" to "Cerrar", "back" to "Atrás", "edit" to "Editar",
        "settings" to "Ajustes", "profile" to "Perfil", "logout" to "Cerrar sesión", "messageHint" to "Mensaje",
        "reply" to "Responder", "translate" to "Traducir", "language" to "Idioma de la app",
        "filterAll" to "Todos", "filterUnread" to "No leídos", "filterFavorites" to "Favoritos", "filterGroups" to "Grupos",
        "filterArchived" to "Archivados", "status" to "Estados", "channels" to "Canales", "follow" to "Seguir",
        "following" to "Siguiendo", "communitiesTitle" to "Comunidades", "recentCalls" to "Llamadas recientes",
        "theme" to "Tema", "privacy" to "Privacidad", "account" to "Cuenta", "notifications" to "Notificaciones",
        "storageAndData" to "Almacenamiento y datos", "searchLanguages" to "Buscar entre 40+ idiomas..."
    ),
    "de" to mapOf(
        "navChats" to "Chats", "navUpdates" to "Aktuelles", "navCommunities" to "Communitys", "navCalls" to "Anrufe",
        "search" to "Suchen", "cancel" to "Abbrechen", "save" to "Speichern", "delete" to "Löschen",
        "create" to "Erstellen", "send" to "Senden", "close" to "Schließen", "back" to "Zurück", "edit" to "Bearbeiten",
        "settings" to "Einstellungen", "profile" to "Profil", "logout" to "Abmelden", "messageHint" to "Nachricht",
        "reply" to "Antworten", "translate" to "Übersetzen", "language" to "App-Sprache",
        "filterAll" to "Alle", "filterUnread" to "Ungelesen", "filterFavorites" to "Favoriten", "filterGroups" to "Gruppen",
        "filterArchived" to "Archiviert", "status" to "Status", "channels" to "Kanäle", "follow" to "Folgen",
        "following" to "Abonniert", "communitiesTitle" to "Communitys", "recentCalls" to "Letzte Anrufe",
        "theme" to "Design", "privacy" to "Datenschutz", "account" to "Konto", "notifications" to "Benachrichtigungen",
        "storageAndData" to "Speicher & Daten", "searchLanguages" to "40+ Sprachen durchsuchen..."
    ),
    "tr" to mapOf(
        "navChats" to "Sohbetler", "navUpdates" to "Güncellemeler", "navCommunities" to "Topluluklar", "navCalls" to "Aramalar",
        "search" to "Ara", "cancel" to "İptal", "save" to "Kaydet", "delete" to "Sil",
        "create" to "Oluştur", "send" to "Gönder", "close" to "Kapat", "back" to "Geri", "edit" to "Düzenle",
        "settings" to "Ayarlar", "profile" to "Profil", "logout" to "Çıkış", "messageHint" to "Mesaj",
        "reply" to "Yanıtla", "translate" to "Çevir", "language" to "Uygulama Dili",
        "filterAll" to "Tümü", "filterUnread" to "Okunmamış", "filterFavorites" to "Favoriler", "filterGroups" to "Gruplar",
        "filterArchived" to "Arşiv", "status" to "Durum", "channels" to "Kanallar", "follow" to "Takip Et",
        "following" to "Takip ediliyor", "communitiesTitle" to "Topluluklar", "recentCalls" to "Son Aramalar",
        "theme" to "Tema", "privacy" to "Gizlilik", "account" to "Hesap", "notifications" to "Bildirimler",
        "storageAndData" to "Depolama ve Veri", "searchLanguages" to "40+ dil arasında ara..."
    ),
    "fa" to mapOf(
        "navChats" to "گفتگوها", "navUpdates" to "به‌روزرسانی‌ها", "navCommunities" to "انجمن‌ها", "navCalls" to "تماس‌ها",
        "search" to "جستجو", "cancel" to "لغو", "save" to "ذخیره", "delete" to "حذف",
        "create" to "ایجاد", "send" to "ارسال", "close" to "بستن", "back" to "بازگشت", "edit" to "ویرایش",
        "settings" to "تنظیمات", "profile" to "پروفایل", "logout" to "خروج", "messageHint" to "پیام...",
        "reply" to "پاسخ", "translate" to "ترجمه", "language" to "زبان برنامه",
        "filterAll" to "همه", "filterUnread" to "خوانده‌نشده", "filterFavorites" to "علاقه‌مندی", "filterGroups" to "گروه‌ها",
        "filterArchived" to "بایگانی", "status" to "وضعیت", "channels" to "کانال‌ها", "follow" to "دنبال کردن",
        "following" to "دنبال شده", "communitiesTitle" to "انجمن‌ها", "recentCalls" to "تماس‌های اخیر",
        "theme" to "پوسته", "privacy" to "حریم خصوصی", "account" to "حساب کاربری", "notifications" to "اعلان‌ها",
        "storageAndData" to "حافظه و داده", "rtlLabel" to "راست‌به‌چپ", "searchLanguages" to "جستجو در بیش از ۴۰ زبان..."
    ),
    "ur" to mapOf(
        "navChats" to "چیٹس", "navUpdates" to "اپ ڈیٹس", "navCommunities" to "کمیونٹیز", "navCalls" to "کالز",
        "search" to "تلاش", "cancel" to "منسوخ", "save" to "محفوظ کریں", "delete" to "حذف کریں",
        "create" to "بنائیں", "send" to "بھیجیں", "close" to "بند کریں", "back" to "واپس", "edit" to "ترمیم",
        "settings" to "سیٹنگز", "profile" to "پروفائل", "logout" to "لاگ آؤٹ", "messageHint" to "پیغام لکھیں...",
        "reply" to "جواب", "translate" to "ترجمہ", "language" to "ایپ کی زبان",
        "filterAll" to "سب", "filterUnread" to "نہ پڑھے گئے", "filterFavorites" to "پسندیدہ", "filterGroups" to "گروپس",
        "filterArchived" to "آرکائیو", "status" to "اسٹیٹس", "channels" to "چینلز", "follow" to "فالو کریں",
        "following" to "فالو کر رہے ہیں", "communitiesTitle" to "کمیونٹیز", "recentCalls" to "حالیہ کالز",
        "theme" to "تھیم", "privacy" to "پرائیویسی", "account" to "اکاؤنٹ", "notifications" to "اطلاعات",
        "storageAndData" to "اسٹوریج اور ڈیٹا", "rtlLabel" to "دائیں سے بائیں", "searchLanguages" to "40 سے زائد زبانیں تلاش کریں..."
    ),
    "he" to mapOf(
        "navChats" to "צ'אטים", "navUpdates" to "עדכונים", "navCommunities" to "קהילות", "navCalls" to "שיחות",
        "search" to "חיפוש", "cancel" to "ביטול", "save" to "שמירה", "delete" to "מחיקה",
        "settings" to "הגדרות", "language" to "שפת האפליקציה", "translate" to "תרגם", "reply" to "השב"
    ),
    "ku" to mapOf(
        "navChats" to "گفتوگۆکان", "navUpdates" to "نوێکارییەکان", "navCommunities" to "کۆمەڵگاکان", "navCalls" to "پەیوەندییەکان",
        "search" to "گەڕان", "cancel" to "هەڵوەشاندنەوە", "save" to "پاشەکەوت", "delete" to "سڕینەوە",
        "settings" to "ڕێکخستنەکان", "language" to "زمانی ئەپ", "translate" to "وەرگێڕان", "reply" to "وەڵام"
    ),
    "ru" to mapOf(
        "navChats" to "Чаты", "navUpdates" to "Обновления", "navCommunities" to "Сообщества", "navCalls" to "Звонки",
        "search" to "Поиск", "cancel" to "Отмена", "save" to "Сохранить", "delete" to "Удалить",
        "settings" to "Настройки", "messageHint" to "Сообщение", "reply" to "Ответить", "translate" to "Перевести",
        "language" to "Язык приложения", "theme" to "Тема", "privacy" to "Конфиденциальность", "account" to "Аккаунт"
    ),
    "zh" to mapOf(
        "navChats" to "聊天", "navUpdates" to "动态", "navCommunities" to "社群", "navCalls" to "通话",
        "search" to "搜索", "cancel" to "取消", "save" to "保存", "delete" to "删除",
        "settings" to "设置", "messageHint" to "输入消息", "reply" to "回复", "translate" to "翻译",
        "language" to "应用语言", "theme" to "主题", "privacy" to "隐私", "account" to "账户"
    ),
    "ja" to mapOf(
        "navChats" to "チャット", "navUpdates" to "最新情報", "navCommunities" to "コミュニティ", "navCalls" to "通話",
        "search" to "検索", "cancel" to "キャンセル", "save" to "保存", "delete" to "削除",
        "settings" to "設定", "messageHint" to "メッセージ", "reply" to "返信", "translate" to "翻訳",
        "language" to "アプリの言語", "theme" to "テーマ", "privacy" to "プライバシー", "account" to "アカウント"
    ),
    "ko" to mapOf(
        "navChats" to "채팅", "navUpdates" to "업데이트", "navCommunities" to "커뮤니티", "navCalls" to "통화",
        "search" to "검색", "cancel" to "취소", "save" to "저장", "delete" to "삭제",
        "settings" to "설정", "messageHint" to "메시지", "reply" to "답장", "translate" to "번역",
        "language" to "앱 언어", "theme" to "테마", "privacy" to "개인정보", "account" to "계정"
    ),
    "hi" to mapOf(
        "navChats" to "चैट", "navUpdates" to "अपडेट", "navCommunities" to "कम्युनिटी", "navCalls" to "कॉल",
        "search" to "खोजें", "cancel" to "रद्द करें", "save" to "सहेजें", "delete" to "हटाएं",
        "settings" to "सेटिंग्स", "messageHint" to "संदेश", "reply" to "जवाब दें", "translate" to "अनुवाद करें",
        "language" to "ऐप की भाषा", "theme" to "थीम", "privacy" to "गोपनीयता", "account" to "खाता"
    ),
    "pt" to mapOf(
        "navChats" to "Conversas", "navUpdates" to "Atualizações", "navCommunities" to "Comunidades", "navCalls" to "Chamadas",
        "search" to "Pesquisar", "cancel" to "Cancelar", "save" to "Salvar", "delete" to "Excluir",
        "settings" to "Configurações", "messageHint" to "Mensagem", "reply" to "Responder", "translate" to "Traduzir",
        "language" to "Idioma do app", "theme" to "Tema", "privacy" to "Privacidade", "account" to "Conta"
    ),
    "it" to mapOf(
        "navChats" to "Chat", "navUpdates" to "Aggiornamenti", "navCommunities" to "Community", "navCalls" to "Chiamate",
        "search" to "Cerca", "cancel" to "Annulla", "save" to "Salva", "delete" to "Elimina",
        "settings" to "Impostazioni", "messageHint" to "Messaggio", "reply" to "Rispondi", "translate" to "Traduci",
        "language" to "Lingua dell'app", "theme" to "Tema", "privacy" to "Privacy", "account" to "Account"
    ),
    "id" to mapOf(
        "navChats" to "Chat", "navUpdates" to "Pembaruan", "navCommunities" to "Komunitas", "navCalls" to "Panggilan",
        "search" to "Cari", "cancel" to "Batal", "save" to "Simpan", "delete" to "Hapus",
        "settings" to "Setelan", "messageHint" to "Pesan", "reply" to "Balas", "translate" to "Terjemahkan",
        "language" to "Bahasa aplikasi", "theme" to "Tema", "privacy" to "Privasi", "account" to "Akun"
    )
)

fun stringsForLanguage(code: String): AppStrings {
    val base = code.lowercase().substringBefore("-")
    val isRtl = WorldLanguages.byCode(code).isRtl
    return AppStrings(
        languageCode = code,
        isRtl = isRtl,
        overrides = languageOverridesMap[base].orEmpty()
    )
}

val LocalAppStrings = staticCompositionLocalOf { AppStrings() }
