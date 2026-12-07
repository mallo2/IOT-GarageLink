package core.health

import java.util.concurrent.atomic.AtomicLong
import scala.concurrent.duration.*

object ArduinoHealth{
  private val NotReceived = -1L
  private val lastValidDataMillis = new AtomicLong(NotReceived)

  def markDataReceived(): Unit = lastValidDataMillis.set(System.currentTimeMillis())

  def isUp(nowMillis: Long = System.currentTimeMillis(), timeout: FiniteDuration = 15.seconds): Boolean = {
    val lastReceived = lastValidDataMillis.get()
    lastReceived != NotReceived && nowMillis - lastReceived <= timeout.toMillis
  }
}