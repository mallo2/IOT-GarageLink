package core.api.controllers

import core.traits.ControllerEndpoints
import core.health.ArduinoHealth
import core.traits.ApiController
import io.circe.generic.auto.*
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import scala.concurrent.Future

final case class HealthResponse(server: String, arduino: String)

class HealthController extends ControllerEndpoints{
  private val health =
    endpoint
      .get
      .in("health")
      .out(jsonBody[HealthResponse])
      .serverLogicSuccess[Future] { _ =>
        val arduino = if ArduinoHealth.isUp() then "OK" else "DOWN"
        Future.successful(HealthResponse("OK", arduino))
      }

  val endpoints: List[ServerEndpoint[Any, Future]] = List(health)
}
