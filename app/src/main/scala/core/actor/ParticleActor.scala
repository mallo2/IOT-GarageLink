package core.actor

import core.api.controllers.ParticleValue
import core.datatype.ReceivedParticleData
import org.apache.pekko.actor.Props

object ParticleActor {
  export HistoryActor.{Get, GetAll}

  /**
   * Create Props for a Particle Actor .
   *
   * @return a Props for creating a Particle Actor.
   */
  def props(): Props = Props(new ParticleActor)
}

class ParticleActor extends HistoryActor[ParticleValue](100) {
  override protected def extractValue(particleData: Any ): Option[ParticleValue]= {
    particleData match{
      case particleData: ReceivedParticleData =>Some(ParticleValue(particleData.ufp, particleData.fp, particleData.p, particleData.time))
      case _ => None
    }
  }
}