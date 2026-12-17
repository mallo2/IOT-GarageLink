
package core.datagetter

import core.actor.RFIDActor.toolTags
import core.datatype._
import java.time.LocalDateTime
import scala.util.Random

object FakeDataGenerator {

  private val random = new Random()

  private def currentTime: String =
    LocalDateTime.now().withNano(0).toString

  // Génération de données de particules
  def generateParticleData(): ReceivedParticleData = {
    ReceivedParticleData(
      id = "pms5003",
      ufp = random.nextDouble() * 100,
      fp = random.nextDouble() * 100,
      p = random.nextDouble() * 100,
      time = currentTime
    )
  }

  // Génération de données de température et humidité
  def generateTempData(): ReceivedTempData = {
    ReceivedTempData(
      id = "dht11",
      temperature = -10 + random.nextDouble() * 50,
      humidity = random.nextDouble() * 100,
      time = currentTime
    )
  }

  // Génération de données RFID
  def generateRfidData(): ReceivedRfidData = {
    ReceivedRfidData(
      tag = toolTags(random.nextInt(toolTags.size)),
      time = currentTime
    )
  }

  // Génération d'un type de données aléatoire
  def generateRandomData(): ReceivedData = {
    random.nextInt(3) match {
      case 0 => generateParticleData()
      case 1 => generateTempData()
      case 2 => generateRfidData()
    }
  }
}
