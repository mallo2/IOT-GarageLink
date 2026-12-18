
package core.actor.fake

import core.actor.RFIDActor.toolTags
import core.datatype._
import java.time.LocalDateTime
import scala.util.Random

object FakeDataGenerator {

  private val random = new Random()

  private def currentTime: String =
    LocalDateTime.now().withNano(0).toString

  // Generating particle data
  def generateParticleData(): ReceivedParticleData = {
    ReceivedParticleData(
      id = "pms5003",
      ufp = random.nextDouble() * 100,
      fp = random.nextDouble() * 100,
      p = random.nextDouble() * 100,
      time = currentTime
    )
  }

  // Generating temp data
  def generateTempData(): ReceivedTempData = {
    ReceivedTempData(
      id = "dht11",
      temperature = -10 + random.nextDouble() * 50,
      humidity = random.nextDouble() * 100,
      time = currentTime
    )
  }

  // Generating RFID data
  def generateRfidData(): ReceivedRfidData = {
    ReceivedRfidData(
      tag = toolTags(random.nextInt(toolTags.size)),
      time = currentTime
    )
  }

  // Generating weight data
  def generateWeightData(): ReceivedWeightData = {
    ReceivedWeightData(
      weight = random.nextDouble() * 750,
      time = currentTime
    )
  }

  // Generating Random data type data
  def generateRandomData(): ReceivedData = {
    random.nextInt(4) match {
      case 0 => generateParticleData()
      case 1 => generateTempData()
      case 2 => generateRfidData()
      case 3 => generateWeightData()
    }
  }
}
