package core.api.controllers

import core.actor.{TemperatureActor, WeightActor}
import core.traits.ControllerEndpoints
import io.circe.generic.auto.*
import org.apache.pekko.actor.ActorRef
import org.apache.pekko.pattern.ask
import org.apache.pekko.util.Timeout
import sttp.model.StatusCode
import sttp.tapir.*
import sttp.tapir.generic.auto.*
import sttp.tapir.json.circe.*
import sttp.tapir.server.ServerEndpoint

import scala.concurrent.duration.*
import scala.concurrent.{ExecutionContext, Future}

// DTO that will be transformed into JSON
final case class WeightValue(weight: Double)
final case class WeightHistory(weightValues: Vector[WeightValue])

class WeightController(weightActor: ActorRef)(using ExecutionContext) extends ControllerEndpoints{

  // Timeout for the ask to get a response and avoid infinite asking
  private given Timeout = Timeout(3.seconds)

  private val base = endpoint.get.in("weight")

  private val current =
    base
      .out(jsonBody[WeightValue])
      .errorOut(statusCode(StatusCode.NotFound))
      .serverLogic[Future] { _ =>
        (weightActor ? WeightActor.Get)
          .mapTo[Option[WeightValue]]
          .map(_.toRight(()))
      }

  private val history =
    base
      .in("history")
      .out(jsonBody[WeightHistory])
      .serverLogicSuccess[Future] { _ =>
        (weightActor ? WeightActor.GetAll)
          .mapTo[Vector[WeightValue]]
          .map(WeightHistory.apply)
      }

  val endpoints: List[ServerEndpoint[Any, Future]] = List(current, history)
}