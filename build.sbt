lazy val root = (project in file("."))
  .settings(
    name := "audio-routing",
    scalaVersion := "3.10.1",
    organization := "io.github.kinetxai"
  )
  .settings(
    run / fork := true,
    scalacOptions ++= Seq(
      "-no-indent"
    )
  )
  .settings(
    libraryDependencies ++= Seq(
      // cats-effect
      "org.typelevel" %% "cats-effect" % "3.7.1",
      // logging
      "org.typelevel" %% "log4cats-slf4j" % "2.8.0",
      "ch.qos.logback" % "logback-classic" % "1.5.38",
      // config
      "com.typesafe" % "config" % "1.4.3",
      // javafx (windows)
      ("org.openjfx" % "javafx-base" % "25").classifier("win"),
      ("org.openjfx" % "javafx-graphics" % "25").classifier("win"),
      ("org.openjfx" % "javafx-controls" % "25").classifier("win"),
      // atlantafx (modern themes & controls)
      "io.github.mkpaz" % "atlantafx-base" % "2.1.0",
      // ikonli (microsoft fluent ui vector icons)
      "org.kordamp.ikonli" % "ikonli-javafx" % "12.4.0",
      "org.kordamp.ikonli" % "ikonli-fluentui-pack" % "12.4.0"
    )
  )
