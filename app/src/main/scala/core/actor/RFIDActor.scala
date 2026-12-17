package core.actor

import org.apache.pekko.actor.{Actor, ActorLogging, ActorRef, Props}

object RFIDActor {

  enum ToolState:
    case In, Out 

  final case class Scan(tag: String, time: String) 
  final case class Get(tag: String) 
  case object GetAll 

  private[core] val toolTags = List("hammer", "screwdriver", "wrench")

    /**
   * Create Props for a RFIDActor .
   *
   * @param notificationsActor acteur qui envoie les push
   * @return a Props for creating a RFIDActor
   */
  def props(notificationsActor: ActorRef): Props =
    Props(new RFIDActor(notificationsActor))
}

class RFIDActor(notificationsActor: ActorRef) extends Actor with ActorLogging {
  import RFIDActor._

  private var states: Map[String, ToolState] = toolTags.map(tag => tag -> ToolState.In).toMap

  def receive: Receive = {
    case Scan(tag, time) =>
      states.get(tag) match
        case Some(current) =>
          val next = if current == ToolState.In then ToolState.Out else ToolState.In
          states = states.updated(tag, next)
          log.info("Tool {} : {} -> {} at {}", tag, current, next, time)
          
          if next == ToolState.In then
            notificationsActor ! NotificationsActor.ToolAvailable(tag)

        case None =>
          log.warning("Unknown tag {} ignored", tag)

    case Get(tag) => sender() ! states.get(tag)
    case GetAll   => sender() ! states
  }
}