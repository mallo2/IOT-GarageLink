package core.actor

import core.actor.FilteringActor.FilterConfig
import core.datatype.{ReceivedParticleData, ReceivedRfidData, ReceivedTempData, ReceivedWeightData}
import org.apache.pekko.actor.{Actor, ActorRef, Props}

import java.time.{LocalDateTime, Duration}
import scala.util.Try
import scala.util.Success
import scala.util.Failure


object FilteringActor {

  /**
   * Config to set up the filtering
   *
   * @param maxParticleAge The maximum amount of time authorized between particle data timestamp and current time
   * @param maxTempAge The maximum amount of time authorized between temperature/humidity data timestamp and current time
   * @param maxRFIDAge The maximum amount of time authorized between RFID data timestamp and current time
   *
   * @param minTemperature The minimum value authorized for temperature (value included)
   * @param maxTemperature The maximum value authorized for temperature (value included)
   * @param minHumidity The minimum value authorized for humidity (value included)
   * @param maxHumidity The maximum value authorized for humidity (value included)
   */
  case class FilterConfig(
                     maxParticleAge: Int = 30,
                     maxTempAge: Int = 30,
                     maxRFIDAge: Int= 30,
                     maxWeightAge: Int= 30,

                     minTemperature: Double = -40.0,
                     maxTemperature: Double = 85.0,
                     minHumidity: Double = -40.0,
                     maxHumidity: Double = 850,
                     minWeight: Double = 0,
                     maxWeight: Double = 750
                   )

  /**
   * Create Props for a FilteringActor
   *
   * @param nextActor The next actor to whom the data will be sent
   *
   *
   * @return a Props for creating a FilteringActor
   */
  def props(nextActor: ActorRef , filterConfig: FilterConfig): Props = Props(new FilteringActor(nextActor,filterConfig))
}

class FilteringActor(nextActor: ActorRef, filterConfig: FilterConfig) extends Actor {

  def receive: Receive = {

    case temperatureData: ReceivedTempData =>
      if ( isValidTime(temperatureData.time, filterConfig.maxTempAge) &&
          isBetween(temperatureData.temperature, filterConfig.minTemperature, filterConfig.maxTemperature) &&
          isBetween(temperatureData.humidity, filterConfig.minHumidity, filterConfig.maxHumidity)
      ) {
        nextActor ! temperatureData
      }

    case particleData: ReceivedParticleData =>
      if (isValidTime(particleData.time, filterConfig.maxParticleAge)){
        nextActor ! particleData
      }

    case rfidData: ReceivedRfidData =>
      if (isValidTime(rfidData.time, filterConfig.maxRFIDAge)) {
        nextActor ! rfidData
      }

    case weightData: ReceivedWeightData =>
      if (isValidTime(weightData.time,filterConfig.maxWeightAge)&&
        isBetween(weightData.weight,filterConfig.minWeight,filterConfig.maxWeight)
      ) {
        nextActor ! weightData
      }

  }


  /**
   * Check whether the difference between a timestamp and the current time is lower or equals than maxTimeDifferenceAuthorised
   *
   * @param dataTime the timestamp that should be compared with the current time
   * @param maxTimeDifferenceAuthorised the maximum difference authorized between the timestamp and the current time
   *
   * @return True if the difference between dataTime and current time is lower or equals than maxTimeDifferenceAuthorised, false otherwise
   */
  def isValidTime(dataTime: String, maxTimeDifferenceAuthorised: Int): Boolean = {
    val currentTime = LocalDateTime.now()

    Try(LocalDateTime.parse(dataTime)) match {

      case Success(parsedTime) =>
        val difference = Duration.between(parsedTime, currentTime).getSeconds

        difference >= 0 && difference <= maxTimeDifferenceAuthorised

      case Failure(_) =>
        false
    }
  }

  /**
   * Check that a numeric value is contained between min and max (included)
   *
   * @param value the value that you want to check
   * @param min the minimum value
   * @param max the maximum value
   *
   * @return True if min<= value <= max ,false otherwise
   */
  def isBetween[T](value: T, min: T, max: T)(implicit num: Numeric[T]): Boolean = {
    num.gteq(value, min) && num.lteq(value, max)
  }

}
