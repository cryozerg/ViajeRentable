package com.cryozerg.viajerentable.data

object VehicleCatalog {
    private val data: Map<String, Map<String, IntRange>> = linkedMapOf(
        "Audi" to mapOf("A1" to 2011..2026, "A3" to 2012..2026, "A4" to 2012..2026, "Q2" to 2017..2026, "Q3" to 2012..2026, "Q5" to 2012..2026),
        "Baic" to mapOf("X35" to 2018..2026, "X55" to 2018..2026, "Senova X25" to 2017..2024),
        "BMW" to mapOf("Serie 1" to 2012..2026, "Serie 3" to 2012..2026, "X1" to 2012..2026, "X3" to 2012..2026, "X5" to 2012..2026),
        "BYD" to mapOf("Dolphin" to 2023..2026, "Dolphin Mini" to 2024..2026, "Yuan Plus" to 2023..2026, "Yuan Pro" to 2024..2026, "Song Plus" to 2023..2026, "Seal" to 2024..2026, "Han" to 2023..2026, "Tang" to 2023..2026, "F3" to 2010..2020),
        "Changan" to mapOf("Alsvin" to 2021..2026, "CS15" to 2017..2026, "CS35" to 2015..2023, "CS35 Plus" to 2019..2026, "CS55" to 2018..2023, "CS55 Plus" to 2022..2026, "CS75 Plus" to 2023..2026, "CX70" to 2017..2024, "Eado Plus" to 2023..2026, "Hunter" to 2020..2026, "MD201" to 2018..2024, "UNI-K" to 2023..2026, "UNI-T" to 2022..2026, "UNI-V" to 2024..2026),
        "Chery" to mapOf("Tiggo 2" to 2017..2026, "Tiggo 3" to 2015..2024, "Tiggo 4" to 2018..2026, "Tiggo 7" to 2018..2026, "Tiggo 8" to 2019..2026, "Arrizo 5" to 2017..2025),
        "Chevrolet" to mapOf("Onix" to 2017..2026, "Onix Sedan" to 2021..2026, "Sail" to 2011..2024, "Spark" to 2010..2023, "Spark GT" to 2011..2022, "Tracker" to 2013..2026, "Groove" to 2021..2026, "Montana" to 2023..2026, "Captiva" to 2008..2026, "Cruze" to 2010..2023, "Aveo" to 2008..2022, "Spin" to 2013..2026, "N400" to 2019..2026),
        "Citroën" to mapOf("C3" to 2013..2026, "C4 Cactus" to 2018..2026, "C4" to 2012..2025, "Berlingo" to 2012..2026, "C-Elysée" to 2013..2022),
        "DFSK" to mapOf("Glory 500" to 2020..2026, "Glory 560" to 2018..2026, "Glory 580" to 2017..2026, "Seres 3" to 2021..2026),
        "Dodge" to mapOf("Journey" to 2012..2024, "Durango" to 2012..2026),
        "Fiat" to mapOf("Cronos" to 2018..2026, "Argo" to 2018..2026, "Mobi" to 2017..2026, "Pulse" to 2022..2026, "Strada" to 2014..2026, "Fiorino" to 2012..2026),
        "Ford" to mapOf("Fiesta" to 2011..2023, "Focus" to 2012..2024, "EcoSport" to 2013..2024, "Escape" to 2013..2026, "Explorer" to 2013..2026, "Ranger" to 2012..2026, "Territory" to 2020..2026, "Maverick" to 2022..2026, "Bronco Sport" to 2021..2026),
        "Geely" to mapOf("Coolray" to 2021..2026, "Emgrand" to 2018..2026, "GX3 Pro" to 2024..2026, "Okavango" to 2022..2026),
        "GWM" to mapOf("Poer" to 2021..2026, "Haval Jolion" to 2021..2026, "Haval H6" to 2021..2026, "Ora 03" to 2024..2026),
        "Haval" to mapOf("Jolion" to 2021..2026, "H6" to 2021..2026, "Dargo" to 2023..2026),
        "Honda" to mapOf("City" to 2012..2026, "Civic" to 2012..2026, "Fit" to 2012..2026, "HR-V" to 2016..2026, "CR-V" to 2012..2026, "WR-V" to 2017..2026, "BR-V" to 2017..2026),
        "Hyundai" to mapOf("Accent" to 2012..2026, "Grand i10" to 2015..2026, "i20" to 2015..2026, "Elantra" to 2016..2026, "Tucson" to 2016..2026, "Creta" to 2016..2026, "Venue" to 2020..2026, "Santa Fe" to 2015..2026, "Kona" to 2018..2026, "Staria" to 2022..2026),
        "JAC" to mapOf("JS2" to 2017..2026, "JS3" to 2018..2026, "JS4" to 2021..2026, "JS8" to 2022..2026, "T8" to 2019..2026),
        "Jeep" to mapOf("Renegade" to 2016..2026, "Compass" to 2017..2026, "Commander" to 2022..2026, "Wrangler" to 2012..2026),
        "Jetour" to mapOf("X70" to 2023..2026, "X70 Plus" to 2023..2026, "Dashing" to 2024..2026),
        "Kia" to mapOf("Rio" to 2012..2026, "Soluto" to 2019..2026, "Morning" to 2012..2026, "Picanto" to 2012..2026, "Cerato" to 2013..2026, "Sportage" to 2016..2026, "Seltos" to 2020..2026, "Sonet" to 2021..2026, "Carens" to 2013..2026),
        "Mazda" to mapOf("Mazda 2" to 2012..2026, "Mazda 3" to 2012..2026, "Mazda 6" to 2012..2025, "CX-3" to 2016..2026, "CX-30" to 2020..2026, "CX-5" to 2013..2026, "BT-50" to 2012..2026),
        "Mercedes-Benz" to mapOf("Clase A" to 2013..2026, "Clase C" to 2012..2026, "GLA" to 2014..2026, "GLC" to 2016..2026),
        "MG" to mapOf("MG3" to 2012..2026, "ZS" to 2017..2026, "ZX" to 2021..2026, "HS" to 2020..2026, "4 EV" to 2023..2026, "5" to 2021..2026, "One" to 2024..2026, "GT" to 2022..2026, "RX5" to 2023..2026),
        "Mitsubishi" to mapOf("Mirage" to 2013..2026, "Lancer" to 2012..2024, "ASX" to 2012..2026, "Outlander" to 2013..2026, "L200" to 2012..2026, "Montero Sport" to 2013..2026, "Eclipse Cross" to 2019..2026),
        "Nissan" to mapOf("Versa" to 2012..2026, "Sentra" to 2013..2026, "Kicks" to 2017..2026, "March" to 2012..2024, "Note" to 2013..2024, "X-Trail" to 2015..2026, "Qashqai" to 2015..2026, "Navara" to 2015..2026, "NP300" to 2015..2026),
        "Peugeot" to mapOf("208" to 2013..2026, "2008" to 2017..2026, "3008" to 2017..2026, "301" to 2013..2024, "308" to 2013..2026, "Partner" to 2012..2026, "Rifter" to 2019..2026),
        "Ram" to mapOf("700" to 2015..2026, "1000" to 2019..2026, "1500" to 2013..2026, "Rampage" to 2024..2026),
        "Renault" to mapOf("Kwid" to 2017..2026, "Stepway" to 2016..2026, "Logan" to 2014..2026, "Sandero" to 2014..2026, "Duster" to 2012..2026, "Captur" to 2016..2026, "Oroch" to 2016..2026, "Koleos" to 2014..2026),
        "Seat" to mapOf("Ibiza" to 2012..2026, "Arona" to 2018..2026, "Ateca" to 2017..2026, "Leon" to 2013..2026),
        "SsangYong" to mapOf("Tivoli" to 2016..2026, "Korando" to 2013..2026, "Rexton" to 2013..2026, "Musso" to 2016..2026),
        "Subaru" to mapOf("Impreza" to 2012..2026, "XV" to 2013..2026, "Forester" to 2013..2026, "Outback" to 2013..2026),
        "Suzuki" to mapOf("Swift" to 2012..2026, "Baleno" to 2016..2026, "Dzire" to 2018..2026, "Alto" to 2013..2026, "Celerio" to 2015..2024, "S-Presso" to 2020..2026, "Vitara" to 2016..2026, "Grand Vitara" to 2023..2026, "Jimny" to 2019..2026, "Ertiga" to 2019..2026, "XL7" to 2021..2026),
        "Toyota" to mapOf("Yaris" to 2014..2026, "Corolla" to 2014..2026, "RAV4" to 2015..2026, "Hilux" to 2012..2026, "Raize" to 2022..2026, "Corolla Cross" to 2021..2026, "Agya" to 2023..2026, "Yaris Cross" to 2024..2026, "Rush" to 2018..2026, "Fortuner" to 2016..2026),
        "Volkswagen" to mapOf("Gol" to 2012..2023, "Polo" to 2014..2026, "Virtus" to 2018..2026, "T-Cross" to 2019..2026, "Nivus" to 2021..2026, "Taos" to 2021..2026, "Tiguan" to 2013..2026, "Saveiro" to 2014..2026, "Amarok" to 2012..2026),
        "Volvo" to mapOf("XC40" to 2018..2026, "XC60" to 2012..2026, "XC90" to 2012..2026),
    )

    val brands: List<String> = data.keys.sorted()

    fun modelsFor(brand: String): List<String> =
        data.entries.firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }?.value?.keys?.sorted() ?: emptyList()

    fun yearsFor(brand: String, model: String): List<String> {
        val models = data.entries.firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }?.value ?: return emptyList()
        val range = models.entries.firstOrNull { it.key.equals(model.trim(), ignoreCase = true) }?.value ?: return emptyList()
        return (range.last downTo range.first).map { it.toString() }
    }
}
