package app

import app.AppConfig.StageConfig
import cats.effect.IO
import com.typesafe.config.{Config, ConfigFactory}

class AppConfig(
    val stageConfig: StageConfig
)

object AppConfig {

  class StageConfig(val minWidth: Int, val minHeight: Int) {
    val title: String = "Audio Routing"
  }

  def load: IO[AppConfig] =
    for {
      config <- IO.delay(ConfigFactory.load())

      stageConfig <- parseStageConfig(config.getConfig("stage"))
    } yield AppConfig(stageConfig)

  private def parseStageConfig(config: Config) =
    IO.delay(
      StageConfig(
        minWidth = config.getInt("min-width"),
        minHeight = config.getInt("min-height")
      )
    )
}
