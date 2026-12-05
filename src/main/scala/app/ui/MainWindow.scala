package app.ui

import app.AppConfig.UIConfig
import atlantafx.base.theme.{PrimerDark, Styles}
import cats.effect.std.Dispatcher
import cats.effect.{Deferred, IO, Resource}
import javafx.application.{Application, Platform}
import javafx.geometry.Pos
import javafx.scene.Scene
import javafx.scene.control.Label
import javafx.scene.layout.StackPane
import javafx.stage.Stage

import scala.util.control.NonFatal

class MainWindow(config: UIConfig) {

  def run(): IO[Unit] =
    Dispatcher.parallel[IO].use { dispatcher =>
      for {
        closeSignal <- Deferred[IO, Unit]
        _ <- javafxResource(dispatcher, closeSignal).use { _ =>
          closeSignal.get
        }
      } yield ()
    }

  private def javafxResource(dispatcher: Dispatcher[IO], closeSignal: Deferred[IO, Unit]): Resource[IO, Unit] =
    Resource.make(startPlatform(dispatcher, closeSignal))(_ => stopPlatform)

  private def startPlatform(dispatcher: Dispatcher[IO], closeSignal: Deferred[IO, Unit]): IO[Unit] =
    IO.async_[Unit] { cb =>
      Platform.startup(() => {
        try {
          Application.setUserAgentStylesheet(PrimerDark().getUserAgentStylesheet)

          val stage = Stage()
          stage.setTitle(config.stageTitle)
          stage.setScene(createScene())
          stage.setMinWidth(config.stageMinDim.width)
          stage.setMinHeight(config.stageMinDim.height)
          stage.centerOnScreen()

          stage.setOnCloseRequest { _ =>
            dispatcher.unsafeRunAndForget(closeSignal.complete(()).void)
          }

          stage.show()
          cb(Right(()))
        } catch {
          case NonFatal(t) => cb(Left(t))
        }
      })
    }

  private def stopPlatform: IO[Unit] =
    IO.blocking(Platform.exit())

  private def createScene(): Scene = {
    val label = Label("Coming Soon")
    label.getStyleClass.add(Styles.TITLE_1)

    val root = StackPane(label)
    root.setAlignment(Pos.CENTER)

    Scene(root, config.sceneDefaultDim.width, config.sceneDefaultDim.height)
  }
}
