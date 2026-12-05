package app

import app.ui.MainWindow
import cats.effect.{ExitCode, IO, IOApp}

object Main extends IOApp {

  def run(args: List[String]): IO[ExitCode] =
    for {
      config <- AppConfig.load
      _ <- MainWindow(config.uiConfig).run()
    } yield ExitCode.Success
}
