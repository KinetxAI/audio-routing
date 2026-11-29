
lazy val root = (project in file("."))
  .settings(
    name := "audio-routing",
    scalaVersion := "3.10.1",
    organization := "io.github.kinetxai"
  )
  .settings(
    scalacOptions ++= Seq(
      "-no-indent"
    )
  )
