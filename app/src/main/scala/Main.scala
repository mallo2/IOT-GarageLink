import com.phidget22.VoltageRatioInput
import core.actor.datagetter.{RFIDListenerActor, UDPListenerActor, WeightListenerActor}
import core.actor.{DispatcherActor, FilteringActor, NotificationsActor, ParticleActor, RFIDActor, TemperatureActor, WeightActor}
import core.actor.fake.FakeDataGeneratorActor
import core.api.HttpServer
import core.api.controllers.{HealthController, NotificationsController, ParticleController, RFIDController, TemperatureController, WeightController}
import core.config.AppConfig
import core.service.NotificationsPush
import org.apache.pekko.actor.typed.scaladsl.adapter.*
import org.apache.pekko.actor.{ActorRef, ActorSystem}
import org.apache.pekko.actor.typed

import scala.concurrent.duration.Duration
import scala.concurrent.{Await, ExecutionContext}

final case class Actors(
                         temperature: ActorRef,
                         particle: ActorRef,
                         weight: ActorRef,
                         rfid: ActorRef,
                         notifications: ActorRef,
                         dispatcher: ActorRef,
                         udpListener: ActorRef,
                         rfidListener: ActorRef,
                         weightListener: ActorRef,
                         filteringActor: ActorRef,
                         fakeDataGeneratorActor: ActorRef,
)

private def createActors()(using system: ActorSystem, notificationsPush: NotificationsPush): Actors ={
  val temperature = system.actorOf(TemperatureActor.props(), "temp")
  val particle = system.actorOf(ParticleActor.props(), "particle")
  val weight= system.actorOf(WeightActor.props(), "weight")
  val notificationsActor = system.actorOf(NotificationsActor.props(notificationsPush), "notifications")
  val rfid = system.actorOf(RFIDActor.props(notificationsActor), "rfid")

  val dispatcher  = system.actorOf(DispatcherActor.props(temperature, particle, rfid, weight), "dispatch")
  val filteringConfig = FilteringActor.FilterConfig()
  val filteringActor = system.actorOf(FilteringActor.props(dispatcher, filteringConfig), "filtering")

  val sensor= new VoltageRatioInput()
  val weightListener= system.actorOf(WeightListenerActor.props(filteringActor,sensor),"weight-listener")
  val udpListener = system.actorOf(UDPListenerActor.props(filteringActor, AppConfig.udpHost, AppConfig.udpPort), "udp")
  val rfidListener = system.actorOf(RFIDListenerActor.props(filteringActor), "rfid-listener")
  val fakeDataGeneratorActor= system.actorOf(FakeDataGeneratorActor.props(filteringActor),"fake-data")

  Actors(temperature, particle, weight,rfid, notificationsActor, dispatcher, udpListener, rfidListener,weightListener,filteringActor, fakeDataGeneratorActor)
}

private def startHttpServer(actors: Actors)(using typedSystem: typed.ActorSystem[Nothing], ec: ExecutionContext, notificationsPush: NotificationsPush): Unit = {
  HttpServer.start(
      controllers = List(
        HealthController(),
        TemperatureController(actors.temperature),
        ParticleController(actors.particle),
        RFIDController(actors.rfid),
        NotificationsController(actors.notifications, notificationsPush),
        WeightController(actors.weight)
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

@main def main(): Unit = {
  given system: ActorSystem = ActorSystem("iot")
  given typedSystem: typed.ActorSystem[Nothing] = system.toTyped
  given ExecutionContext = system.dispatcher
  given notificationsPush: NotificationsPush = new NotificationsPush()

  val actors = createActors()
  startHttpServer(actors)

  sys.addShutdownHook(system.terminate())
  Await.result(system.whenTerminated, Duration.Inf)
}