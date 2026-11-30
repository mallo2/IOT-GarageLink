
package core.actor.datagetter

import core.datagetter.FakeDataGenerator
import org.apache.pekko.actor.{Actor, ActorRef, Props}
import scala.concurrent.duration._

object FakeDataGeneratorActor {

  def props(nextActor: ActorRef): Props =
    Props(new FakeDataGeneratorActor(nextActor))
}

class FakeDataGeneratorActor(nextActor: ActorRef) extends Actor {

  import context.dispatcher

  override def preStart(): Unit = {
    self ! "GENERATE"
  }

  override def receive: Receive = {

    case "GENERATE" =>
      val data = FakeDataGenerator.generateRandomData()

      nextActor ! data

      context.system.scheduler.scheduleOnce(
        1.second,
        self,
        "GENERATE"
      )
  }
}
