# WakeOnLanHTTPRest
[![Build](https://github.com/mauro-midolo/WakeOnLanHTTPRest/actions/workflows/build.yml/badge.svg)](https://github.com/mauro-midolo/WakeOnLanHTTPRest/actions/workflows/build.yml) [![Reliability Rating](https://img.shields.io/sonar/reliability_rating/mauro-midolo_WakeOnLanHTTPRest?server=https%3A%2F%2Fsonarcloud.io&logo=sonarcloud&label=reliability)](https://sonarcloud.io/dashboard?id=mauro-midolo_WakeOnLanHTTPRest) [![Security Rating](https://img.shields.io/sonar/security_rating/mauro-midolo_WakeOnLanHTTPRest?server=https%3A%2F%2Fsonarcloud.io&logo=sonarcloud&label=security)](https://sonarcloud.io/dashboard?id=mauro-midolo_WakeOnLanHTTPRest) [![Coverage](https://img.shields.io/sonar/coverage/mauro-midolo_WakeOnLanHTTPRest?server=https%3A%2F%2Fsonarcloud.io&logo=sonarcloud&label=coverage)](https://sonarcloud.io/dashboard?id=mauro-midolo_WakeOnLanHTTPRest)

A small web service that starts up any computer of the local network using the Wake-on-LAN (WOL) protocol,
from an always-on device such as a Raspberry Pi.

## Scenario
![scenario](https://cloud.githubusercontent.com/assets/10880247/19399841/bdd538ca-9253-11e6-8fc0-9f51d5abdb18.PNG)

## Requirements
* Java 17 or newer
* The computer to wake up must have Wake-on-LAN enabled (BIOS/UEFI and network card settings)

## Installation
1. Download `WakeOnLanHTTPRest-<version>.zip` from the [latest release](https://github.com/mauro-midolo/WakeOnLanHTTPRest/releases/latest) and unzip it.
2. Edit `server.properties` (see [Configuration](#configuration)): set at least `mac.address` and `security.password`.
3. Start the service, either:
   * as a **systemd service** (recommended): follow the instructions at the top of `wakeonlan.service`;
   * or with the script: `./startService.sh start` (also `stop`, `restart`, `status`; the log is written to `WakeOnLanHTTPRest.log`).
4. Check that the service is running: [http://localhost:8080/command/status](http://localhost:8080/command/status)

To update an installation made with systemd to the latest release, run `sudo ./update_jar.sh [/opt/wol] [wakeonlan]`.

## Configuration
The configuration is read from `server.properties` in the working directory of the process (the folder of the jar).

| Property            | Default | Description                                                                                  |
|---------------------|---------|----------------------------------------------------------------------------------------------|
| `mac.address`       |         | MAC address of the computer started by `/command/start/{password}` (`00:11:22:33:44:55` or `00-11-22-33-44-55`) |
| `security.password` |         | Password required by the start endpoints. **If it is empty every start request is rejected.** |
| `server.port`       | `8080`  | HTTP port                                                                                    |
| `wol.port`          | `9`     | UDP port of the magic packet                                                                 |

Every property can also be set with an environment variable (e.g. `SECURITY_PASSWORD`, `MAC_ADDRESS`, `SERVER_PORT`)
or a command line argument (e.g. `java -jar WakeOnLanHTTPRest.jar --server.port=9090`).

The magic packet is sent to the broadcast address of every active network interface of the server.

## HTTP REST API

### Check status
`GET /command/status`

Returns `{"Status":"OK"}` when the application is running.

### Start up the computer set in the configuration file
`GET /command/start/{password}`

For security reasons it always returns `{"Status":"OK"}`, even when the password is wrong.

### Start up any computer, specifying its MAC address
`GET /command/start/{password}/{mac-address}`

For security reasons it always returns `{"Status":"OK"}`, even when the password is wrong.
If the MAC address is malformed it returns `400 Bad Request` with `{"Status":"KO","Error":"Invalid MAC address"}`.

## Security notes
* The password is part of the URL: do not expose the service directly on the Internet.
  If you need remote access, use a VPN or a reverse proxy with HTTPS and authentication.
* Change the default password and make `server.properties` readable only by the user running the service (`chmod 600 server.properties`).
* Wrong password attempts are logged.

## Build from source
```bash
mvn -f WakeOnLanHTTPRest verify
```
The runnable jar (`WakeOnLanHTTPRest.jar`) and the distribution zip are created in `WakeOnLanHTTPRest/target/`.

### Release
Releases are automatic: every push on `master` runs the build and all the tests and, only if they pass,
publishes a new GitHub Release (tag `vX.Y.Z`) with the jar and the distribution zip.
Other branches and pull requests only run the build and the tests.

The version is computed by [`.github/scripts/next-version.sh`](.github/scripts/next-version.sh):
* by default the patch number of the latest release is increased (e.g. `2.4.1` → `2.4.2`);
* to release a new minor or major version, change the version in `WakeOnLanHTTPRest/pom.xml`
  (e.g. `2.5.0-SNAPSHOT` → next release `2.5.0`).

## Support the project with a donation
This project is open source and free, but if you want to support us and help us continue to maintain and improve it, you can make a donation through PayPal.
Any contribution, no matter how small, is greatly appreciated and will help us keep the project active and healthy. Thank you for your support!

[![Donate](https://img.shields.io/static/v1?label=PayPal&message=Buy%20Me%20a%20Coffee&color=green&logo=PayPal)](https://paypal.me/mauromi?country.x=IT&locale.x=it_IT)
