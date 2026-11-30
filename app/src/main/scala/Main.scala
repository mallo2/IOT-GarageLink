import core.actor.datagetter.{FakeDataGeneratorActor, RFIDListenerActor, UDPListenerActor}
import core.actor.{DispatcherActor, FilteringActor, ParticleActor, RFIDActor, TemperatureActor}
import core.api.HttpServer
import core.api.controllers.{HealthController, ParticleController, TemperatureController, RFIDController}
import core.config.AppConfig
import org.apache.pekko.actor.typed.scaladsl.adapter.*
import org.apache.pekko.actor.{ActorRef, ActorSystem}
import org.apache.pekko.actor.typed

import scala.concurrent.duration.Duration
import scala.concurrent.{Await, ExecutionContext}

final case class Actors(
                         temperature: ActorRef,
                         particle: ActorRef,
                         rfid: ActorRef,
                         dispatcher: ActorRef,
                         udpListener: ActorRef,
                         rfidListener: ActorRef,
                         filteringActor: ActorRef,
                         fakeDataGeneratorActor: ActorRef,
)

private def createActors()(using system: ActorSystem): Actors ={
  val temperature = system.actorOf(TemperatureActor.props(), "temp")
  val particle  = system.actorOf(ParticleActor.props(), "particle")
  val rfid        = system.actorOf(RFIDActor.props(), "rfid")

  val dispatcher  = system.actorOf(DispatcherActor.props(temperature, particle, rfid), "dispatch")
  val filteringConfig = FilteringActor.FilterConfig()
  val filteringActor = system.actorOf(FilteringActor.props(dispatcher, filteringConfig), "filtering")

  val udpListener = system.actorOf(UDPListenerActor.props(filteringActor, AppConfig.udpHost, AppConfig.udpPort), "udp")
  val rfidListener = system.actorOf(RFIDListenerActor.props(filteringActor), "rfid-listener")
  val fakeDataGeneratorActor= system.actorOf(FakeDataGeneratorActor.props(filteringActor),"fake-data")


  Actors(temperature, particle, rfid, dispatcher, udpListener, rfidListener, filteringActor,fakeDataGeneratorActor)
}

private def startHttpServer(actors: Actors)(using typed.ActorSystem[Nothing], ExecutionContext): Unit = {
  HttpServer
    .start(
      controllers = List(
        HealthController(),
        TemperatureController(actors.temperature),
        ParticleController(actors.particle),
        RFIDController(actors.rfid)
      ),
      host = AppConfig.httpHost,
      port = AppConfig.httpPort,
      allowedOrigins = AppConfig.corsAllowedOrigins
    )
    .foreach { binding =>
      val port = binding.localAddress.getPort
      println(s"Server started at http://localhost:$port")
      println(s"Swagger UI: http://localhost:$port/docs")
    }
}

@main def main(): Unit ={
  given system: ActorSystem                     = ActorSystem("iot")
  given typedSystem: typed.ActorSystem[Nothing] = system.toTyped
  given ExecutionContext                        = system.dispatcher

  val actors = createActors()
  startHttpServer(actors)

  sys.addShutdownHook(system.terminate())
  Await.result(system.whenTerminated, Duration.Inf)
}