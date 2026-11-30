package core.api.controllers

import core.traits.ControllerEndpoints
import sttp.tapir.*
import sttp.tapir.server.ServerEndpoint

import scala.concurrent.Future

class HealthController extends ControllerEndpoints{
  private val health =
    endpoint
      .get
      .in("health")
      .out(stringBody)
      .serverLogicSuccess[Future](_ => Future.successful("OK"))

  val endpoints: List[ServerEndpoint[Any, Future]] = List(health)
}
