package dev.saefulrdevs.applymate.domain.usecases

import dev.saefulrdevs.applymate.domain.entities.FollowUpLanguage
import dev.saefulrdevs.applymate.domain.entities.JobApplication
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class FollowUpTone(val title: String) {
    POLITE_CHECK_IN("Check-In"),
    POST_INTERVIEW_THANK_YOU("Thank You"),
    FINAL_STATUS_CHECK("Final Check")
}

data class FollowUpDraft(
    val subject: String,
    val body: String
)

object FollowUpComposer {
    fun compose(
        app: JobApplication,
        tone: FollowUpTone,
        language: FollowUpLanguage,
        candidateName: String
    ): FollowUpDraft {
        val sender = candidateName.trim().ifEmpty { "Saya" }
        val hr = app.hrName.trim()
        val role = app.role
        val company = app.company

        return when (language) {
            FollowUpLanguage.INDONESIAN -> {
                val greeting = if (hr.isEmpty()) "Halo Tim Rekrutmen $company," else "Halo Kak $hr,"
                when (tone) {
                    FollowUpTone.POLITE_CHECK_IN -> FollowUpDraft(
                        subject = "Follow-Up Lamaran $role — $sender",
                        body = """
                            $greeting

                            Semoga dalam keadaan sehat. Saya $sender, ingin menanyakan perkembangan lamaran saya untuk posisi $role di $company yang saya kirim melalui ${app.platform.title}.

                            Saya masih sangat antusias untuk bergabung dan siap melengkapi informasi tambahan atau mengikuti tahap selanjutnya jika diperlukan.

                            Terima kasih banyak atas waktu dan kesempatannya.

                            Salam hangat,
                            $sender
                        """.trimIndent()
                    )
                    FollowUpTone.POST_INTERVIEW_THANK_YOU -> FollowUpDraft(
                        subject = "Terima Kasih — Interview $role ($sender)",
                        body = """
                            $greeting

                            Terima kasih banyak atas waktu dan diskusi menariknya pada sesi interview untuk posisi $role di $company.

                            Diskusi tadi membuat saya semakin yakin dan bersemangat untuk bisa berkontribusi bersama tim. Jika ada hal tambahan yang perlu saya siapkan untuk tahap berikutnya, silakan kabari saya.

                            Salam hangat,
                            $sender
                        """.trimIndent()
                    )
                    FollowUpTone.FINAL_STATUS_CHECK -> FollowUpDraft(
                        subject = "Konfirmasi Status Lamaran $role — $sender",
                        body = """
                            $greeting

                            Izin follow-up terakhir terkait status proses rekrutmen untuk posisi $role di $company. Apabila posisi tersebut sudah terisi atau masih dalam pertimbangan, saya sangat menghargai kabar singkatnya.

                            Terima kasih atas perhatiannya dan semoga sukses selalu untuk tim $company.

                            Salam hangat,
                            $sender
                        """.trimIndent()
                    )
                }
            }
            FollowUpLanguage.ENGLISH -> {
                val greeting = if (hr.isEmpty()) "Hi $company Recruiting Team," else "Hi $hr,"
                when (tone) {
                    FollowUpTone.POLITE_CHECK_IN -> FollowUpDraft(
                        subject = "Follow-up: $role Application — $sender",
                        body = """
                            $greeting

                            Hope you're doing well. I'm writing to briefly check in on the status of my application for the $role position at $company submitted via ${app.platform.title}.

                            I remain very interested in the role and would be happy to share any additional details or proceed with the next steps.

                            Thank you for your time and consideration.

                            Best regards,
                            $sender
                        """.trimIndent()
                    )
                    FollowUpTone.POST_INTERVIEW_THANK_YOU -> FollowUpDraft(
                        subject = "Thank you — $role Interview ($sender)",
                        body = """
                            $greeting

                            Thank you for taking the time to speak with me regarding the $role role at $company. I really enjoyed learning more about the team and the engineering challenges ahead.

                            Please let me know if there is any additional information I can provide as you move forward.

                            Best regards,
                            $sender
                        """.trimIndent()
                    )
                    FollowUpTone.FINAL_STATUS_CHECK -> FollowUpDraft(
                        subject = "Checking in: $role at $company — $sender",
                        body = """
                            $greeting

                            I wanted to send one final check-in regarding my application for the $role role at $company. Even a brief update on whether the position is still open would be greatly appreciated.

                            Thank you again for your time and consideration.

                            Best regards,
                            $sender
                        """.trimIndent()
                    )
                }
            }
        }
    }

    fun normalizePhoneForWhatsApp(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        return if (digits.startsWith("0")) "62${digits.drop(1)}" else digits
    }

    fun whatsAppUrl(phone: String, message: String): String {
        val normalized = normalizePhoneForWhatsApp(phone)
        val encoded = encodeQuery(message)
        val path = if (normalized.isEmpty()) "" else "/$normalized"
        return "https://wa.me$path?text=$encoded"
    }

    fun mailtoUrl(email: String, subject: String, body: String): String {
        val cleanEmail = email.trim()
        return "mailto:$cleanEmail?subject=${encodeQuery(subject)}&body=${encodeQuery(body)}"
    }

    private fun encodeQuery(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
