package com.example.core

data class CountryOption(
    val name: String,
    val flag: String,
    val defaultCurrency: String,
    val defaultLat: Double,
    val defaultLng: Double
)

object GlobalCatalog {
    val countries = listOf(
        CountryOption("All Countries", "🌍", "USD", 0.0, 20.0),
        CountryOption("Kenya", "🇰🇪", "KSh", -1.2921, 36.8219),
        CountryOption("Uganda", "🇺🇬", "UGX", 0.3476, 32.5825),
        CountryOption("Tanzania", "🇹🇿", "TZS", -6.7924, 39.2083),
        CountryOption("Rwanda", "🇷🇼", "RWF", -1.9403, 29.8739),
        CountryOption("Nigeria", "🇳🇬", "NGN", 6.5244, 3.3792),
        CountryOption("Ghana", "🇬🇭", "GHS", 5.6037, -0.1870),
        CountryOption("South Africa", "🇿🇦", "ZAR", -33.9249, 18.4241),
        CountryOption("Ethiopia", "🇪🇹", "ETB", 9.0320, 38.7469),
        CountryOption("United States", "🇺🇸", "USD", 40.7128, -74.0060),
        CountryOption("United Kingdom", "🇬🇧", "GBP", 51.5074, -0.1278),
        CountryOption("Canada", "🇨🇦", "CAD", 43.6532, -79.3832),
        CountryOption("Australia", "🇦🇺", "AUD", -33.8688, 151.2093),
        CountryOption("UAE", "🇦🇪", "AED", 25.2048, 55.2708),
        CountryOption("Saudi Arabia", "🇸🇦", "SAR", 24.7136, 46.6753),
        CountryOption("Qatar", "🇶🇦", "QAR", 25.2854, 51.5310),
        CountryOption("India", "🇮🇳", "INR", 19.0760, 72.8777),
        CountryOption("China", "🇨🇳", "CNY", 31.2304, 121.4737),
        CountryOption("France", "🇫🇷", "EUR", 48.8566, 2.3522),
        CountryOption("Germany", "🇩🇪", "EUR", 52.5200, 13.4050),
        CountryOption("Italy", "🇮🇹", "EUR", 41.9028, 12.4964),
        CountryOption("Spain", "🇪🇸", "EUR", 40.4168, -3.7038),
        CountryOption("Portugal", "🇵🇹", "EUR", 38.7223, -9.1393),
        CountryOption("Switzerland", "🇨🇭", "CHF", 47.3769, 8.5417),
        CountryOption("Japan", "🇯🇵", "JPY", 35.6762, 139.6503),
        CountryOption("Singapore", "🇸🇬", "SGD", 1.3521, 103.8198),
        CountryOption("Brazil", "🇧🇷", "BRL", -22.9068, -43.1729),
        CountryOption("Morocco", "🇲🇦", "MAD", 31.6295, -7.9811),
        CountryOption("Greece", "🇬🇷", "EUR", 37.9838, 23.7275)
    )

    val selectableCountries = countries.drop(1)

    val categories = listOf("Rent", "Vacation", "Outings", "Land", "Buy Property")

    val propertyTypes = listOf(
        "House", "Apartment", "Villa", "Hotel", "Cottage",
        "Land", "Commercial", "Office", "Farm", "Other"
    )

    val amenities = listOf(
        "WiFi", "Parking", "Swimming pool", "Security", "Kitchen",
        "Air conditioning", "Generator", "Balcony", "Garden", "Gym",
        "Furnished", "Hot water", "Ocean view", "Solar power", "Borehole",
        "Perimeter wall", "Concierge", "Pet friendly", "EV charging"
    )

    val currencies = listOf("KSh", "USD", "EUR", "GBP", "AED", "ZAR", "NGN", "CAD", "AUD")

    val sizeUnits = listOf("sqm", "sqft", "acres", "hectares")

    val languages = listOf("English", "French", "Spanish", "Arabic", "Swahili", "Portuguese")

    fun flagForCountry(countryName: String): String =
        countries.firstOrNull { it.name.equals(countryName, ignoreCase = true) }?.flag ?: "🌐"

    fun coordinatesForCountry(countryName: String): Pair<Double, Double> {
        val option = selectableCountries.firstOrNull { it.name.equals(countryName, ignoreCase = true) }
        return if (option != null) option.defaultLat to option.defaultLng else 0.0 to 20.0
    }
}
