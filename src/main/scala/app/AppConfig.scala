package app

import app.AppConfig.*
import app.model.Dimension
import cats.effect.IO
import cats.syntax.parallel.*
import com.typesafe.config.{Config, ConfigFactory}

import java.nio.file.{Path, Paths}

class AppConfig(
    val uiConfig: UIConfig,
    val storage: StorageConfig
)

object AppConfig {

  class UIConfig(
      val stageMinDim: Dimension,
      val sceneDefaultDim: Dimension
  ) {
    val stageTitle = "Audio Routing"
  }

  class StorageConfig(val dataDir: Path)

  def load: IO[AppConfig] =
    IO.delay(ConfigFactory.load()).flatMap(parse)

  private def parse(config: Config): IO[AppConfig] =
    (
      parseUIConfig(config.getConfig("ui")),
      parseStorageConfig(config.getConfig("storage"))
    ).parMapN(AppConfig.apply)

  private def parseUIConfig(config: Config) =
    IO.delay(
      UIConfig(
        stageMinDim = parseDimension(config.getConfig("stage"), "min-width", "min-height"),
        sceneDefaultDim = parseDimension(config.getConfig("scene"), "width", "height")
      )
    )

  private def parseStorageConfig(config: Config) =
    IO.delay(
      StorageConfig(
        dataDir = Paths.get(config.getString("data-dir"))
      )
    )

  private def parseDimension(config: Config, widthKey: String, heightKey: String) =
    Dimension(width = config.getInt(widthKey), height = config.getInt(heightKey))
}
