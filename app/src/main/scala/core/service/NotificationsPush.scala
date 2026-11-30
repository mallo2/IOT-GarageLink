package core.service

import io.circe.generic.auto.*
import io.circe.syntax.*

import java.net.URI
import java.net.http.{HttpClient, HttpRequest, HttpResponse}
import scala.concurrent.{ExecutionContext, Future}
import scala.jdk.FutureConverters.*

final case class Notifications(
  to: String, 
  title: String, 
  body: String, 
  sound: String, 
  channelId: String, 
  data: Map[String, String],
)

class NotificationsPush(using ExecutionContext):
  private val http = HttpClient.newHttpClient()
  private val endpoint = URI.create("https://exp.host/--/api/v2/push/send")

  def sendToolAvailable(tokens: Vector[String], toolName: String): Future[Unit] =
    if tokens.isEmpty then Future.unit
    else
      val messages = tokens.map: token =>
        Notifications(
          to = token,
          title = "Outil disponible",
          body = s"« $toolName » est de retour dans le garage.",
          sound = "default",
          channelId = "tool-availability",
          data = Map("toolName" -> toolName),
        )
      
      Future
        .traverse(messages.grouped(100).toVector): batch =>
          val request = HttpRequest
            .newBuilder(endpoint)
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(batch.asJson.noSpaces))
            .build()
          http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).asScala
        .map(_ => ())