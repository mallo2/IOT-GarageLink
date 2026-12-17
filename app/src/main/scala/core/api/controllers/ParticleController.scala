package core.api.controllers

import core.actor.ParticleActor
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
final case class ParticleValue(ufp: Double, fp: Double, p: Double, time: String)
final case class ParticleHistory(particleValues: Vector[ParticleValue])

class ParticleController(particleActor: ActorRef)(using ExecutionContext) extends ControllerEndpoints{

  // Timeout for the ask to get a response and avoid infinite asking
  private given Timeout = Timeout(3.seconds)

  private val base = endpoint.get.in("particle")

  private val current =
    base
      .out(jsonBody[ParticleValue])
      .errorOut(statusCode(StatusCode.NotFound))
      .serverLogic[Future] { _ =>
        (particleActor ? ParticleActor.Get)
          .mapTo[Option[ParticleValue]]
          .map(_.toRight(()))
      }

  private val history =
    base
      .in("history")
      .out(jsonBody[ParticleHistory])
      .serverLogicSuccess[Future] { _ =>
        (particleActor ? ParticleActor.GetAll)
          .mapTo[Vector[ParticleValue]]
          .map(ParticleHistory.apply)
      }

  val endpoints: List[ServerEndpoint[Any, Future]] = List(current, history)
}