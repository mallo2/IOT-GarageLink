package core.actor.datagetter

import com.phidget22.VoltageRatioInput
import core.datatype.ReceivedWeightData
import org.apache.pekko.actor.{Actor, ActorLogging, ActorRef, Props}

import java.time.LocalDateTime

object WeightListenerActor {

  private case object Attached
  private case object Detached
  private case class VoltageRatio(ratio: Double)


  /**
   * Create Props for a WeightListenerActor .
   *
   * @param nextActor The actor to which the data will be sent
   * @param sensor The object representing the weight sensor
   *
   * @return a Props for creating a WeightListenerActor.
   */
  def props(nextActor: ActorRef, sensor: VoltageRatioInput): Props =
    Props(new WeightListenerActor(nextActor, sensor))
}

class WeightListenerActor(nextActor: ActorRef, sensor: VoltageRatioInput) extends Actor with ActorLogging {

  import WeightListenerActor._

  // Value to make the taring
  private val gain =  889227.185161838
  private var offset: Double= 0
  private val numSamples = 16
  private var sampleTaken= 0

  // Listen to the sensor and send message to actor
  sensor.addAttachListener(_ => self ! Attached)
  sensor.addDetachListener(_ => self ! Detached)
  sensor.addVoltageRatioChangeListener(e => self ! VoltageRatio(e.getVoltageRatio))

  //Set up the sensor
  sensor.setChannel(0)
  sensor.open()

  def receive: Receive = {
    case Attached =>
      sensor.setDataInterval(200)
      sensor.setVoltageRatioChangeTrigger(0)
      sensor.setBridgeEnabled(true)
      offset=0
      sampleTaken=0
      log.info("Weight sensor successfully attached")
      context.become(taring())
  }

  def taring():Receive= {

    case VoltageRatio(ratio) =>
      if(sampleTaken<=numSamples){
        offset += ratio
        sampleTaken+=1
      }else{
        offset = offset / numSamples
        log.info(s"Tare done with offset : $offset")
        context.become(ready())
      }
  }

  def ready(): Receive = {

    case VoltageRatio(ratio) =>
      val grams = (ratio - offset) * gain
      val processed= process_data(grams)
      nextActor ! processed


    case Detached =>
      log.warning("Weighing sensor reader detached, waiting for it to come back")
      context.become(receive)
  }


  /**
   * Transform the rawWeightData into the new expected format
   *
   * @param rawWeightData the raw weight data received from the weight phidget
   * @return The rawWeightData into the new format
   */
  private def process_data(rawWeightData: Double): ReceivedWeightData = {
    val currentTime = LocalDateTime.now().toString
    if(rawWeightData<=0){
      ReceivedWeightData(0, time = currentTime)
    }else{
      ReceivedWeightData(rawWeightData, time = currentTime)
    }


  }

}