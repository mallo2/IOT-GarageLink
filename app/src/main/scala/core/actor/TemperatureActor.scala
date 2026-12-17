package core.actor

import core.api.controllers.TemperatureValue
import core.datatype.ReceivedTempData
import org.apache.pekko.actor.Props

object TemperatureActor {
  export HistoryActor.{Get, GetAll}

  /**
   * Create Props for a Temperature Actor .
   *
   * @return a Props for creating a Temperature Actor.
   */
  def props(): Props = Props(new TemperatureActor)
}

class TemperatureActor extends HistoryActor[TemperatureValue](100) {
  override protected def extractValue(temperatureData: Any): Option[TemperatureValue] = {

     temperatureData match {
       case temperatureData: ReceivedTempData =>
         Some(TemperatureValue(temperatureData.temperature, temperatureData.time))
       case _ => None
     }

  }
}
