package core.actor

import core.service.NotificationsPush
import org.apache.pekko.actor.{Actor, ActorLogging, Props}

import scala.util.control.NonFatal

object NotificationsActor {


  final case class Subscribe(token: String, tool: String)
  final case class Unsubscribe(token: String, tool: String)
  final case class GetTools(token: String)
  final case class ToolAvailable(tool: String)
  
  final case class SubscriptionResult(subscribed: Boolean)
  final case class ToolsResult(tools: Vector[String])

  /**
   * Create Props for a Notifications Actor .
   *
   * @param push services used to push notification to the client
   *
   * @return a Props for creating a Notifications Actor.
   */
  def props(push: NotificationsPush) = Props(new NotificationsActor(push))
}

class NotificationsActor(push: NotificationsPush) extends Actor with ActorLogging{

  import NotificationsActor.*
  import context.dispatcher

  private var subscriptions = Map.empty[String, Set[String]]

  override def preStart(): Unit =
    log.info("NotificationsActor démarré : {}", self.path)

  override def receive: Receive =
    case Subscribe(token, tool) =>
      val currentTools = subscriptions.getOrElse(token, Set.empty)
      subscriptions = subscriptions.updated(token, currentTools + tool)

      sender() ! SubscriptionResult(subscribed = true)

    case Unsubscribe(token, tool) =>
      val remainingTools =
        subscriptions.getOrElse(token, Set.empty) - tool

      subscriptions =
        if remainingTools.isEmpty then subscriptions - token
        else subscriptions.updated(token, remainingTools)

      sender() ! SubscriptionResult(subscribed = false)

    case GetTools(token) =>
      val tools =
        subscriptions
          .getOrElse(token, Set.empty)
          .toVector
          .sorted

      sender() ! ToolsResult(tools)

    case ToolAvailable(tool) =>
      val tokens =
        subscriptions.collect {
          case (token, tools) if tools.contains(tool) => token
        }.toVector

      subscriptions =
        subscriptions.view
          .mapValues(_ - tool)
          .filter { case (_, tools) => tools.nonEmpty }
          .toMap

      if tokens.nonEmpty then
        try
          push
            .sendToolAvailable(tokens, tool)
            .failed
            .foreach { error => log.error(error, "Échec de l'envoi des notifications pour l'outil {}", tool)}
        catch
          case NonFatal(error) => log.error(error, "Impossible de démarrer l'envoi des notifications pour {}", tool)
  }