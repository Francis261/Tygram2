package com.example.data.model

data class CountryCode(
    val iso: String,
    val name: String,
    val dialCode: String,
)

object CountryCodes {
    val all: List<CountryCode> = listOf(
        CountryCode("US", "United States", "+1"),
        CountryCode("GB", "United Kingdom", "+44"),
        CountryCode("DE", "Germany", "+49"),
        CountryCode("FR", "France", "+33"),
        CountryCode("ES", "Spain", "+34"),
        CountryCode("IT", "Italy", "+39"),
        CountryCode("NL", "Netherlands", "+31"),
        CountryCode("PL", "Poland", "+48"),
        CountryCode("UA", "Ukraine", "+380"),
        CountryCode("TR", "Turkey", "+90"),
        CountryCode("AE", "United Arab Emirates", "+971"),
        CountryCode("IN", "India", "+91"),
        CountryCode("SG", "Singapore", "+65"),
        CountryCode("JP", "Japan", "+81"),
        CountryCode("KR", "South Korea", "+82"),
        CountryCode("AU", "Australia", "+61"),
        CountryCode("CA", "Canada", "+1"),
        CountryCode("BR", "Brazil", "+55"),
        CountryCode("MX", "Mexico", "+52"),
        CountryCode("ID", "Indonesia", "+62"),
        CountryCode("SE", "Sweden", "+46"),
        CountryCode("CH", "Switzerland", "+41"),
        CountryCode("NG", "Nigeria", "+234"),
        CountryCode("ZA", "South Africa", "+27"),
    )
}

enum class FeedFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    PHOTOS("Photos"),
    VIDEOS("Videos"),
    LINKS("Links"),
    MEDIA("Media"),
    BOOKMARKED("Bookmarked"),
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    CHANNELS("Channels"),
    POSTS("Posts"),
    CHATS("Chats"),
}

enum class NotificationCategory(val label: String, val key: String) {
    ALL("All", "all"),
    MENTIONS("Mentions", "mentions"),
    REPLIES("Replies", "replies"),
    MESSAGES("Messages", "messages"),
    REACTIONS("Reactions", "reactions"),
    CHANNELS("Channels", "channels"),
}

data class CacheStats(
    val postCount: Int = 0,
    val channelCount: Int = 0,
    val dialogCount: Int = 0,
    val bookmarkCount: Int = 0,
    val mediaBytes: Long = 0L,
)
