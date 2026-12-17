
package core.actor.fake

import core.actor.fake.FakeDataGenerator
import org.apache.pekko.actor.{Actor, ActorRef, Props}
import scala.concurrent.duration._

object FakeDataGeneratorActor {

  private case object Generate
  /**
   * Create Props for a Fake Data Generator Actor
   *
   * @param nextActor The actor to which the fake data will be sended
   *
   * @return a Props for creating a Fake Data Generator Actor
   */
  def props(nextActor: ActorRef): Props =
    Props(new FakeDataGeneratorActor(nextActor))
}

class FakeDataGeneratorActor(nextActor: ActorRef) extends Actor {

  import context.dispatcher
  import FakeDataGeneratorActor._

  override def preStart(): Unit = {
    self ! Generate
  }

  override def receive: Receive = {

    case Generate =>
      val data = FakeDataGenerator.generateRandomData()

      nextActor ! data

      context.system.scheduler.scheduleOnce(
        1.second,
        self,
        Generate
      )
  }
}
