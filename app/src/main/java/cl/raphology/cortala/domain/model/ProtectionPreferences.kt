package cl.raphology.cortala.domain.model

/**
 * Preferencias de protección configurables por el usuario.
 */
data class ProtectionPreferences(
    val blockUnknownNumbers: Boolean = false,
    val allowRepeatedCalls: Boolean = false,
    val blockInternationalCalls: Boolean = false,
    val countryCallingCode: String = DEFAULT_COUNTRY_CODE
) {
    companion object {
        const val DEFAULT_COUNTRY_CODE = "+56"
    }
}

/**
 * Opciones predefinidas de país para normalización y filtro internacional.
 */
data class CountryCallingOption(
    val countryName: String,
    val callingCode: String
) {
    companion object {
        val PRESETS: List<CountryCallingOption> = listOf(
            CountryCallingOption("Chile", "+56"),
            CountryCallingOption("Argentina", "+54"),
            CountryCallingOption("Perú", "+51"),
            CountryCallingOption("Colombia", "+57"),
            CountryCallingOption("México", "+52"),
            CountryCallingOption("España", "+34"),
            CountryCallingOption("Estados Unidos / Canadá", "+1"),
            CountryCallingOption("Brasil", "+55"),
            CountryCallingOption("Uruguay", "+598"),
            CountryCallingOption("Ecuador", "+593"),
            CountryCallingOption("Bolivia", "+591"),
            CountryCallingOption("Paraguay", "+595")
        )
    }
}
