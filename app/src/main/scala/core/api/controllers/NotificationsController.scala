package core.api.controllers

import core.actor.NotificationsActor
import core.service.NotificationsPush
import core.traits.ControllerEndpoints
import io.circe.generic.auto.*
import org.apache.pekko.actor.ActorRef
import org.apache.pekko.pattern.{AskTimeoutException, ask}
import org.apache.pekko.util.Timeout
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import scala.concurrent.duration.*
import NotificationsActor.*

import scala.concurrent.{ExecutionContext, Future}

final case class ToolSubscriptions(tools: Vector[String])

final case class ToolSubscriptionRequest(expoPushToken: String, toolName: String)

final case class SubscriptionState(subscribed: Boolean)

class NotificationsController(notificationsActor: ActorRef, pushClient: NotificationsPush)(using ExecutionContext) extends ControllerEndpoints {

  private type ApiError = (StatusCode, String)

  private given Timeout = Timeout(3.seconds)

  private val base =
    endpoint
      .in("notifications" / "tools")
      .errorOut(statusCode.and(stringBody))

  private def isExpoToken(token: String): Boolean =
    val value = token.trim
    (value.startsWith("ExponentPushToken[") || value.startsWith("ExpoPushToken[")) && value.endsWith("]")

  private def actorFailure[A]: PartialFunction[Throwable, Either[ApiError, A]] =
    case _: AskTimeoutException => Left((StatusCode.ServiceUnavailable, "Le service de notifications ne répond pas."))
    case _ => Left((StatusCode.InternalServerError, "Erreur interne du service de notifications."))

  private val list =
    base.get
      .in(query[String]("token"))
      .out(jsonBody[ToolSubscriptions])
      .serverLogic[Future] { rawToken =>
        val token = rawToken.trim

        if !isExpoToken(token) then
          Future.successful(
            Left((StatusCode.BadRequest, "Jeton Expo invalide.")),
          )
        else
          (notificationsActor ? GetTools(token))
            .mapTo[ToolsResult]
            .map { result =>
              Right(ToolSubscriptions(result.tools)): Either[
                ApiError,
                ToolSubscriptions,
              ]
            }
            .recover(actorFailure[ToolSubscriptions])
      }

  private val subscribe =
    base.post
      .in(jsonBody[ToolSubscriptionRequest])
      .out(jsonBody[SubscriptionState])
      .serverLogic[Future] { request =>
        val token = request.expoPushToken.trim
        val tool = request.toolName.trim

        if !isExpoToken(token) || tool.isEmpty then
          Future.successful(
            Left((StatusCode.BadRequest, "Requête invalide.")),
          )
        else
          (notificationsActor ? Subscribe(token, tool))
            .mapTo[SubscriptionResult]
            .map { result =>
              Right(SubscriptionState(result.subscribed)): Either[
                ApiError,
                SubscriptionState,
              ]
            }
            .recover(actorFailure[SubscriptionState])
      }

  private val unsubscribe =
    base.delete
      .in(jsonBody[ToolSubscriptionRequest])
      .out(jsonBody[SubscriptionState])
      .serverLogic[Future] { request =>
        val token = request.expoPushToken.trim
        val tool = request.toolName.trim

        if !isExpoToken(token) || tool.isEmpty then
          Future.successful(
            Left((StatusCode.BadRequest, "Requête invalide.")),
          )
        else
          (notificationsActor ? Unsubscribe(token, tool))
            .mapTo[SubscriptionResult]
            .map { result =>
              Right(SubscriptionState(result.subscribed)): Either[
                ApiError,
                SubscriptionState,
              ]
            }
            .recover(actorFailure[SubscriptionState])
      }

  override val endpoints: List[ServerEndpoint[Any, Future]] = List(list, subscribe, unsubscribe)
}