package at.ac.tuwien.sepr.groupphase.backend.convertor

import electionguard.ballot.EncryptedBallot
import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import electionguard.core.productionGroup
import electionguard.json2.EncryptedBallotJson
import electionguard.json2.import
import electionguard.json2.publishJson
import electionguard.util.ErrorMessages
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Converter
class EncryptedBallotConvertor: AttributeConverter<EncryptedBallot, String> {
    private val group = productionGroup()

    override fun convertToDatabaseColumn(ballot: EncryptedBallot?): String? {
        if (ballot == null) return null
        val jsonBallot = ballot.publishJson()

        return Json.encodeToString(jsonBallot)
    }

    override fun convertToEntityAttribute(encodedEB: String?): EncryptedBallot? {
        if (encodedEB.isNullOrBlank()) return null
        val dto = Json.decodeFromString<EncryptedBallotJson>(encodedEB)
        val errors = ErrorMessages("EncryptedBallotConverter has produced an error")
        val ballot = dto.import(group, errors)

        requireNotNull(ballot) {
            "Failed to convert encoded EncryptedBallot back to obj: $errors"
        }

        return ballot
    }
}