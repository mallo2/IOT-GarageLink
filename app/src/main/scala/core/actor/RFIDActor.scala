package core.actor

import org.apache.pekko.actor.{Actor, ActorLogging, Props}

object RFIDActor {
  enum ToolState: 
    case In, Out 

  final case class Scan(tag: String, time: String) 
  final case class Get(tag: String) 
  case object GetAll 

  private val Tools = List("hammer", "screwdriver", "wrench")

    /**
   * Create Props for a RFIDActor .
   *
   * @return a Props for creating a RFIDActor
   */
  def props(): Props = Props(new RFIDActor)
}

class RFIDActor extends Actor with ActorLogging {
  import RFIDActor.*

  private var states: Map[String, ToolState] = Tools.map(tag => tag -> ToolState.In).toMap

  def receive: Receive = {
    case Scan(tag, time) =>
      states.get(tag) match
        case Some(current) =>
          val next = if current == ToolState.In then ToolState.Out else ToolState.In
          states = states.updated(tag, next)
          log.info("Tool {} : {} -> {} at {}", tag, current, next, time)

        case None =>
          log.warning("Unknown tag {} ignored", tag)

    case Get(tag) => sender() ! states.get(tag)
    case GetAll   => sender() ! states
  }
}