package core.actor
import core.datatype.{ReceivedParticleData, ReceivedRfidData, ReceivedTempData, ReceivedWeightData}
import org.apache.pekko.actor.{Actor, ActorLogging, ActorRef, Props}


object DispatcherActor {

  /**
   * Create Props for a DispatcherActor .
   *
   * @param temperatureActor The actor to which the temperature data will be dispatched.
   * @param particularActor The actor to which the particular data will be dispatched
   * @param rfidActor The actor to which the RFID data will be dispatched
   * @param weightActor The actor to which the weight data will be dispatched
   *
   * @return a Props for creating a DispatcherActor
   */
   def props(temperatureActor: ActorRef, particularActor: ActorRef, rfidActor: ActorRef,weightActor: ActorRef): Props = Props(new DispatcherActor(temperatureActor,particularActor, rfidActor,weightActor))
}

class DispatcherActor(temperatureActor: ActorRef, particularActor: ActorRef, rfidActor: ActorRef, weightActor: ActorRef) extends Actor with ActorLogging {

  def receive: Receive = {
    case temperatureData: ReceivedTempData =>
      temperatureActor ! temperatureData

    case particleData: ReceivedParticleData =>
      particularActor ! particleData

    case rfidData: ReceivedRfidData =>
      rfidActor ! RFIDActor.Scan(rfidData.tag, rfidData.time)

    case weightData: ReceivedWeightData =>
      weightActor ! weightData

    case other => log.debug(s"value ignored by dispatcher $other")
  }
}
