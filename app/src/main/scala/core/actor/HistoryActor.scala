package core.actor

import org.apache.pekko.actor.{Actor, ActorLogging}

object HistoryActor {
  case object Get
  case object GetAll
}

abstract class HistoryActor [V](maxHistory: Int) extends Actor with ActorLogging {
  import HistoryActor._

  require(maxHistory > 0)

  private var history: Vector[V] = Vector.empty

  protected def extractValue(data: Any): Option[V]

  override def receive: Receive = {
    case Get =>
      sender() ! history.lastOption

    case GetAll =>
      sender() ! history

    case data =>
       extractValue(data) match {
         case Some(d) =>
           history = (history :+ d).takeRight(maxHistory)
         case None => {}
      }

  }
}