package core.actor

import core.api.controllers.WeightValue
import core.datatype.ReceivedWeightData
import org.apache.pekko.actor.Props

object WeightActor {
  export HistoryActor.{Get, GetAll}

  /**
   * Create Props for a Weight Actor .
   *
   * @return a Props for creating a Weight Actor.
   */
  def props(): Props = Props(new WeightActor)
}

class WeightActor extends HistoryActor[WeightValue](100) {
  override protected def extractValue(weightData: Any): Option[WeightValue] = {

    weightData match {
      case weightData: ReceivedWeightData => Some(WeightValue(weightData.weight))
      case _ => None
    }

  }
}
