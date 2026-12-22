package us.haptonstahl.threeam

import java.time.ZoneId

/** [where] includes its preposition, because islands are "on" and cities are "in". */
data class City(val where: String, val flag: String, val zone: ZoneId) {
    /** The name alone: "in Kathmandu" -> "Kathmandu". */
    val name: String get() = where.substringAfter(' ')
}

object Cities {
    // where | country code | zone. ScheduleTest checks that these cover every 3 AM on Earth.
    private const val TABLE = """
        on Baker Island (population: 0)|UM|Etc/GMT+12
        in Pago Pago|AS|Pacific/Pago_Pago
        on Niue|NU|Pacific/Niue
        in Honolulu|US|Pacific/Honolulu
        in Tahiti|PF|Pacific/Tahiti
        in Rarotonga|CK|Pacific/Rarotonga
        in Adak, Alaska|US|America/Adak
        in the Marquesas Islands|PF|Pacific/Marquesas
        in Anchorage|US|America/Anchorage
        in the Gambier Islands|PF|Pacific/Gambier
        in Los Angeles|US|America/Los_Angeles
        in Tijuana|MX|America/Tijuana
        on Pitcairn Island|PN|Pacific/Pitcairn
        in Denver|US|America/Denver
        in Phoenix|US|America/Phoenix
        in Hermosillo|MX|America/Hermosillo
        in Chicago|US|America/Chicago
        in Winnipeg|CA|America/Winnipeg
        in Mexico City|MX|America/Mexico_City
        in Guatemala City|GT|America/Guatemala
        in the Galápagos|EC|Pacific/Galapagos
        on Easter Island|CL|Pacific/Easter
        in New York|US|America/New_York
        in Toronto|CA|America/Toronto
        in Havana|CU|America/Havana
        in Bogotá|CO|America/Bogota
        in Lima|PE|America/Lima
        in Kingston|JM|America/Jamaica
        in Halifax|CA|America/Halifax
        in San Juan|PR|America/Puerto_Rico
        in La Paz|BO|America/La_Paz
        in Manaus|BR|America/Manaus
        in Caracas|VE|America/Caracas
        in Santiago|CL|America/Santiago
        in St. John's, Newfoundland|CA|America/St_Johns
        in Buenos Aires|AR|America/Argentina/Buenos_Aires
        in São Paulo|BR|America/Sao_Paulo
        in Montevideo|UY|America/Montevideo
        in Paramaribo|SR|America/Paramaribo
        in Saint-Pierre|PM|America/Miquelon
        in Nuuk|GL|America/Nuuk
        on Fernando de Noronha|BR|America/Noronha
        on South Georgia|GS|Atlantic/South_Georgia
        in the Azores|PT|Atlantic/Azores
        in Praia|CV|Atlantic/Cape_Verde
        in London|GB|Europe/London
        in Dublin|IE|Europe/Dublin
        in Lisbon|PT|Europe/Lisbon
        in Reykjavík|IS|Atlantic/Reykjavik
        in Accra|GH|Africa/Accra
        in Dakar|SN|Africa/Dakar
        in Timbuktu|ML|Africa/Bamako
        in Paris|FR|Europe/Paris
        in Berlin|DE|Europe/Berlin
        in Rome|IT|Europe/Rome
        in Longyearbyen|SJ|Arctic/Longyearbyen
        in Lagos|NG|Africa/Lagos
        in Tunis|TN|Africa/Tunis
        in Kinshasa|CD|Africa/Kinshasa
        in Athens|GR|Europe/Athens
        in Helsinki|FI|Europe/Helsinki
        in Kyiv|UA|Europe/Kiev
        in Cairo|EG|Africa/Cairo
        in Jerusalem|IL|Asia/Jerusalem
        in Beirut|LB|Asia/Beirut
        in Chișinău|MD|Europe/Chisinau
        in Johannesburg|ZA|Africa/Johannesburg
        in Harare|ZW|Africa/Harare
        in Istanbul|TR|Europe/Istanbul
        in Nairobi|KE|Africa/Nairobi
        in Addis Ababa|ET|Africa/Addis_Ababa
        in Riyadh|SA|Asia/Riyadh
        in Baghdad|IQ|Asia/Baghdad
        in Antananarivo|MG|Indian/Antananarivo
        in Tehran|IR|Asia/Tehran
        in Dubai|AE|Asia/Dubai
        in Tbilisi|GE|Asia/Tbilisi
        in Yerevan|AM|Asia/Yerevan
        in Port Louis|MU|Indian/Mauritius
        in Kabul|AF|Asia/Kabul
        in Karachi|PK|Asia/Karachi
        in Tashkent|UZ|Asia/Tashkent
        in the Maldives|MV|Indian/Maldives
        in Mumbai|IN|Asia/Kolkata
        in Bengaluru|IN|Asia/Kolkata
        in Colombo|LK|Asia/Colombo
        in Kathmandu|NP|Asia/Kathmandu
        in Dhaka|BD|Asia/Dhaka
        in Thimphu|BT|Asia/Thimphu
        in Bishkek|KG|Asia/Bishkek
        in Yangon|MM|Asia/Yangon
        in the Cocos Islands|CC|Indian/Cocos
        in Bangkok|TH|Asia/Bangkok
        in Hanoi|VN|Asia/Ho_Chi_Minh
        in Jakarta|ID|Asia/Jakarta
        on Christmas Island|CX|Indian/Christmas
        in Shanghai|CN|Asia/Shanghai
        in Singapore|SG|Asia/Singapore
        in Manila|PH|Asia/Manila
        in Perth|AU|Australia/Perth
        in Ulaanbaatar|MN|Asia/Ulaanbaatar
        in Eucla, Western Australia|AU|Australia/Eucla
        in Tokyo|JP|Asia/Tokyo
        in Seoul|KR|Asia/Seoul
        in Dili|TL|Asia/Dili
        in Palau|PW|Pacific/Palau
        in Darwin|AU|Australia/Darwin
        in Adelaide|AU|Australia/Adelaide
        in Sydney|AU|Australia/Sydney
        in Brisbane|AU|Australia/Brisbane
        in Port Moresby|PG|Pacific/Port_Moresby
        on Guam|GU|Pacific/Guam
        on Lord Howe Island|AU|Australia/Lord_Howe
        in Nouméa|NC|Pacific/Noumea
        in Honiara|SB|Pacific/Guadalcanal
        in Port Vila|VU|Pacific/Efate
        on Norfolk Island|NF|Pacific/Norfolk
        in Auckland|NZ|Pacific/Auckland
        in Suva|FJ|Pacific/Fiji
        on Tuvalu|TV|Pacific/Funafuti
        on Nauru|NR|Pacific/Nauru
        in the Chatham Islands|NZ|Pacific/Chatham
        in Apia|WS|Pacific/Apia
        in Nukuʻalofa|TO|Pacific/Tongatapu
        on Kiritimati|KI|Pacific/Kiritimati
    """

    // A phone with old time zone data may lack a zone; losing one city beats crashing.
    val all: List<City> = TABLE.trimIndent().lines().filter { it.isNotBlank() }.mapNotNull { line ->
        val (where, country, zone) = line.split("|")
        runCatching { City(where, flag(country), ZoneId.of(zone)) }.getOrNull()
    }

    /** Country code to flag emoji, by way of regional indicator symbols. */
    private fun flag(country: String): String =
        country.map { String(Character.toChars(0x1F1E6 + (it - 'A'))) }.joinToString("")
}
