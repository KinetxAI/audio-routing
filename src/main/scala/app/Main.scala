package app

import app.ui.MainWindow
import cats.effect.{ExitCode, IO, IOApp}
import org.typelevel.log4cats.slf4j.Slf4jLogger

object Main extends IOApp {

  private val logger = Slf4jLogger.getLogger[IO]

  def run(args: List[String]): IO[ExitCode] =
    for {
      _ <- logger.info("Starting Audio Routing")
      config <- AppConfig.load
      _ <- MainWindow(config.uiConfig).run()
      _ <- logger.info("Shutting down Audio Routing")
    } yield ExitCode.Success
}
