package com.theayushyadav11.MessEase.utils

import android.util.Log
import java.util.Properties
import javax.activation.DataHandler
import javax.mail.*
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart
import javax.mail.util.ByteArrayDataSource
import kotlin.concurrent.thread

class MailSender(private val userEmail: String, private val userPassword: String) {

    fun sendEmailWithAttachment(
        toEmail: String,
        subject: String,
        messageBody: String,
        attachment: ByteArray,
        attachmentName: String
    ) {
        thread(name = "MailSender") {
            val properties = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.host", "smtp.gmail.com")
                put("mail.smtp.port", "587")
            }

            val session = Session.getInstance(properties, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(userEmail, userPassword) // Use your app-specific password
                }
            })

            try {
                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress(userEmail))
                    addRecipient(Message.RecipientType.TO, InternetAddress(toEmail))
                    this.subject = subject

                    val messageBodyPart = MimeBodyPart()
                    messageBodyPart.setText(messageBody)

                    val attachmentBodyPart = MimeBodyPart()
                    attachmentBodyPart.dataHandler =
                        DataHandler(ByteArrayDataSource(attachment, "application/pdf"))
                    attachmentBodyPart.fileName = attachmentName

                    setContent(MimeMultipart().apply {
                        addBodyPart(messageBodyPart)
                        addBodyPart(attachmentBodyPart)
                    })
                }

                Transport.send(message)
                Log.d("MailSender", "Email sent with attachment $attachmentName")
            } catch (e: Exception) {
                // An uncaught exception on this thread would kill the app.
                Log.e("MailSender", "Could not send the email", e)
            }
        }
    }
}
