package fr.unica.miage.komeet.application.profiles

import fr.unica.miage.komeet.domain.model.Location
import fr.unica.miage.komeet.domain.model.Profile
import fr.unica.miage.komeet.domain.repository.ProfileRepository
import java.time.Instant
import java.util.UUID

/** Profils entièrement fictifs ; portraits d'illustration, sans lien avec les identités. */
object MoroccanProfiles {
    private data class Demo(val first: String, val last: String, val age: Int,
        val gender: String, val city: String, val region: String, val portrait: Int)

    private val demos = listOf(
        Demo("Salma", "El Amrani", 24, "female", "Rabat", "Rabat-Salé-Kénitra", 44),
        Demo("Yassine", "Bennani", 27, "male", "Rabat", "Rabat-Salé-Kénitra", 32),
        Demo("Nour", "Alaoui", 25, "female", "Casablanca", "Casablanca-Settat", 68),
        Demo("Amine", "El Idrissi", 29, "male", "Casablanca", "Casablanca-Settat", 75),
        Demo("Hiba", "Mansouri", 26, "female", "Marrakech", "Marrakech-Safi", 49),
        Demo("Omar", "Tazi", 31, "male", "Marrakech", "Marrakech-Safi", 46),
        Demo("Aya", "Fassi", 23, "female", "Fès", "Fès-Meknès", 65),
        Demo("Mehdi", "Berrada", 28, "male", "Fès", "Fès-Meknès", 52),
        Demo("Imane", "Chraibi", 30, "female", "Tanger", "Tanger-Tétouan-Al Hoceïma", 76),
        Demo("Adam", "El Khatib", 25, "male", "Tanger", "Tanger-Tétouan-Al Hoceïma", 64)
    )

    /** Insère uniquement les identifiants absents ; ne modifie jamais un profil existant. */
    fun seed(repository: ProfileRepository): Int {
        val createdAt = Instant.now()
        val missing = demos.mapIndexedNotNull { index, demo ->
            val key = "komeet-demo-morocco-${index + 1}"
            val id = UUID.nameUUIDFromBytes(key.toByteArray(Charsets.UTF_8)).toString()
            if (repository.findById(id) != null) null else {
                val folder = if (demo.gender == "female") "women" else "men"
                Profile(
                    id = id, firstName = demo.first, lastName = demo.last,
                    email = "demo.ma.${index + 1}@example.com", age = demo.age,
                    gender = demo.gender, phone = null,
                    location = Location(city = demo.city, department = demo.region, country = "Maroc"),
                    thumbnailUrl = "https://randomuser.me/api/portraits/thumb/$folder/${demo.portrait}.jpg",
                    pictureUrl = "https://randomuser.me/api/portraits/$folder/${demo.portrait}.jpg",
                    source = "komeet-demo-maroc", sourceId = key, createdAt = createdAt
                )
            }
        }
        return if (missing.isEmpty()) 0 else repository.saveAll(missing)
    }
}
