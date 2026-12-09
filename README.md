[![Build Status](https://github.com/dzhw/metadatamanagement/workflows/Build%20and%20Deploy/badge.svg)](https://github.com/dzhw/metadatamanagement/actions) [![Documentation Status](https://readthedocs.org/projects/metadatamanagement/badge/?version=latest)](https://metadatamanagement.readthedocs.io/de/latest/)
[![Known Backend Vulnerabilities](https://snyk.io/test/github/dzhw/metadatamanagement/badge.svg?targetFile=pom.xml)](https://snyk.io/test/github/dzhw/metadatamanagement?targetFile=pom.xml
)[![Known Frontend Vulnerabilities](https://snyk.io/test/github/dzhw/metadatamanagement/badge.svg?targetFile=package.json)](https://snyk.io/test/github/dzhw/metadatamanagement?targetFile=package.json
)[![codecov](https://codecov.io/gh/dzhw/metadatamanagement/branch/development/graph/badge.svg)](https://codecov.io/gh/dzhw/metadatamanagement)[![Mergify Status](https://gh.mergify.io/badges/dzhw/metadatamanagement.png?style=cut)](https://mergify.io)
[![DOI](https://zenodo.org/badge/39431147.svg)](https://zenodo.org/badge/latestdoi/39431147)

# Metadatamanagement (MDM)

The MDM holds the metadata of the data packages which are available in our Research Data Center [FDZ](https://fdz.dzhw.eu). It enables researchers to browse our data packages before signing a contract for using the data. 

# Developing the MDM system

Please checkout the development branch before starting to code and create a new branch starting with your username followed by the backlog items issue number you will be working on:

    git checkout development
    git checkout -b rreitmann/issue1234

Before you can build this project, you must install and configure the following dependencies on your machine:

1.  Java: You need to install a Java 25 JDK on your system (enforced by the Maven build). On Ubuntu you should use [SDKMAN!][] (`sdk install java 25-tem`)
2.  Maven: You need to install maven 3.6.1 or above on your system. On Ubuntu you should use [SDKMAN!][] (`sdk install maven`)
3.  [Node.js][]: Node.js 16.14+ (or 18) and npm (coming with node.js) are required as well (the frontend uses Angular 16, CI builds with Node.js 16). On Ubuntu you should install node using [NVM][] (`nvm install v16`)
4.  Docker: a running Docker daemon is required for `docker-compose` and for the unit tests (see [Running the tests](#running-the-tests)).

On Windows, `patch.exe` has to exist in the PATH. It is distributed as part of git bash, or can be downloaded manually from [GnuWin32][].

## Running on your local machine
Make sure that you have read-write-access on the **data** directory (in your project directory) for Elasticsearch and MongoDB. Specifically **Mac** users need to run the following command to create all data directories before bringing up the containers for the first time:
```bash
mkdir -p data/elasticsearch/data data/mongodb/db
```
Otherwise your Docker Host will attempt to change permissions on the directories and fail.

Use `docker-compose up` to create all containers initially. MongoDB and Elasticsearch will be listening on their default ports. MailDev will show all locally sent email on 8081. (The `identity-provider` container on port 8082 is not used by the application anymore; authentication is handled by the MDM backend itself.) Any time after that use either `docker-compose up` or `docker-compose start`.

Elasticsearch runs in version 8.19 with security enabled. The application connects as user `elastic`
with the password from the environment variable `ELASTIC_PASSWORD` (default: `changeme`, see
`src/main/resources/config/application-local.yml`). If you set `ELASTIC_PASSWORD`, use the same value
for `docker-compose up` and for `mvn spring-boot:run`.

In case elasticsearch does not start successfully, you might need to increase its memory limit
`deploy.resources.limits.memory` in `docker-compose.yml` (currently `1024m`). This change requires
removing and re-creating the container.

You can get a MongoDB dump and restore it locally. The `dump` directory in the project is mounted
read-only into the MongoDB container at `/dump`:
```
$ wget https://metadatamanagement-public.s3.eu-central-1.amazonaws.com/20220926_metadatamanagement_e2e.zip
$ unzip 20220926_metadatamanagement_e2e.zip
$ docker-compose up -d mongodb
$ docker exec mongodb mongorestore --drop --db=metadatamanagement /dump/metadatamanagement
```

MongoDB runs in version 8.3 locally. Dumps created with older MongoDB versions can be restored as
shown above. Data directories (`data/mongodb/db`) created by MongoDB versions before 8.0 cannot be
opened by 8.3: either delete the directory and restore a dump, or upgrade step by step through every
major version (setting the `featureCompatibilityVersion` after each step).

You will need to setup your `~/.m2/settings.xml` so that maven can download a dependency from Github:

```xml
 <settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0
                        http://maven.apache.org/xsd/settings-1.0.0.xsd">
    <servers>
      <server>
        <id>github</id>
        <username>${GITHUB_USERNAME}</username>
        <password>${GITHUB_TOKEN}</password>
      </server>
    </servers>
  </settings>
```

Run `mvn` **first** to start the Spring backend and to **make sure** the frontend Angular constants module has been generated by the Maven Plugin. Run `npm --prefix mdm-frontend start` to start the Angular Frontend.
```shell
mvn clean install -f maven-plugin/pom.xml
mvn spring-boot:run
```

In order for all external services to work on your local machine, you need to set the following environment variables
when starting the Spring Boot application:
* `DATACITE_ENDPOINT` (DataCite REST API, used for registering the DOIs of data and analysis packages)
* `DATACITE_USERNAME`
* `DATACITE_PASSWORD`
* `DARA_PID_ENDPOINT` (da|ra PID service, used for registering variable PIDs; disabled in production)
* `DARA_PID_USERNAME`
* `DARA_PID_PASSWORD`

Starting the application from the command line would look like this:
```sh
DATACITE_ENDPOINT="https://api.test.datacite.org" \
DATACITE_USERNAME="bob" \
DATACITE_PASSWORD="secret" \
DARA_PID_ENDPOINT="https://dara.service/variables/" \
DARA_PID_USERNAME="alice" \
DARA_PID_PASSWORD="pid-secret" \
    mvn spring-boot:run
```
Use `sensitive_variables.tf` to fill in the **correct credentials**.

If you run the backend on your machine for the first time, or you have restored a
mongodb dump, then you need to setup/reindex the elasticsearch indices. Therefore, login as admin to the application,
go to `Administration` on the left, navigate to `External Services` and then
click the red button `Reindex` for the Elasticsearch service. Reindexing can take up to 1 hour.

## Running the tests

The backend unit tests start their own MongoDB (`mongo:8.3`) and Elasticsearch (`8.19.6`) containers
via [Testcontainers](https://testcontainers.com) (see `src/test/java/eu/dzhw/fdz/metadatamanagement/AbstractTest.java`),
so a running Docker daemon is required. The `docker-compose` services do not need to be running.

    mvn test

The default Maven profile `local` skips PMD, JaCoCo and the frontend build. To run the same checks
as the CI pipeline use a CI profile (see [Building for the dev environment](#building-for-the-dev-environment)):

    mvn -Pdev clean verify

The JaCoCo coverage report is written to `target/test-results/coverage/jacoco/`. PMD ignores generated
sources (`target/generated-sources`, e.g. QueryDSL classes). Coverage is uploaded to Codecov only by the
`Build and Deploy` workflow, i.e. for the branches `development`, `test` and `master`.

## Maintaining ELSST

Check the current ELSST release before every MDM release and whenever CESSDA announces a new
ELSST version: https://elsst.cessda.eu/releases.

The GitHub Actions workflow `.github/workflows/check-elsst-version.yml` checks this monthly,
can be started manually, and also runs on pull requests touching the ELSST integration files.
If the scheduled monthly check fails, it opens one GitHub issue named `ELSST version check failed`
and fails the workflow run.

If the current ELSST version changed, update the MDM integration in these places:

1. `mdm-frontend/src/app/legacy/common/i18n/directives/tageditor/elsst-search.service.js`
   - update the `vocab=elsst-*` parameter used for ELSST searches.
2. `mdm-frontend/src/app/legacy/common/i18n/directives/tageditor/tag-editor-elsst.controller.js`
   - update the ELSST detail page URL.
3. `src/main/java/eu/dzhw/fdz/metadatamanagement/projectmanagement/service/DataCiteService.java`
   - update the DataCite `schemeUri` and ELSST `valueUri` base URL.
4. `mdm-frontend/src/app/legacy/datapackagemanagement/configuration/translations-de.js`
   and `mdm-frontend/src/app/legacy/datapackagemanagement/configuration/translations-en.js`
   - update the ELSST info text if the release notes require wording changes.

After updating, search the repository for the previous version string, for example `elsst-4`,
and verify that no active integration URL still points to the old ELSST version.

Manual verification:

1. Search for an ELSST keyword in the MDM tag editor.
2. Open an ELSST keyword detail link from the MDM UI.
3. Check that DataCite metadata for a data package with ELSST keywords contains the current
   ELSST URLs.

## Building a docker image

The docker image for the metadatamanagement server app is built during the Maven `install` phase
(requires a running Docker daemon), e.g.

    mvn -Pdev clean install

Do not run `mvn deploy` locally: it publishes the artifact to GitHub Packages and pushes the image to
the AWS container registry.

`docker-compose-app.yml` is meant to run a locally built image (profile `local-minified`) together with
all its dependent containers:

    docker-compose -f docker-compose.yml -f docker-compose-app.yml up -d --build

Note: the `local-minified` profile and `docker-compose-app.yml` are currently outdated (the profile
references a non-existing Angular build configuration, and the compose file lacks the Elasticsearch
credentials and the `DATACITE_*` variables).

## Building for the dev environment

Our CI pipeline (`deploy/build.sh`) builds the project with `mvn -P<dev|test|prod> clean javadoc:javadoc install`.
So before pushing to Github in order to be sure you won't fail the build you should run:

    mvn -Pdev clean verify

This runs PMD, the unit tests (Docker required, see [Running the tests](#running-the-tests)), JaCoCo
and the production build of the frontend (`ng build --configuration dev`, output in `src/main/webapp/dist`).

End-to-end tests were written with the Robot Framework (`src/test/robotframework`). They are not run automatically anymore (the `nightly-e2e-tests.yml` workflow is only started manually and is currently not maintained). Further info can be found [here](https://github.com/dzhw/metadatamanagement/wiki/Robot-Framework).


## Tweet 

#### Authentication
When an analysis package or data package is released with version >=1.0.0, the user can optionally post a message about 
the release on X (formerly Twitter).

To set this up, you need to have an X Developer Account (Free Access Level) and your projects' api 
credentials `consumer key` and `consumer secret`. Be aware that the current [Free Access Level](https://developer.twitter.com/en/docs/twitter-api)
is limited to 50 tweets/24h; 1,500 tweets/month; 1 environment; 1 project.

Make your credentials `consumer key` and `consumer secret` accessible by the `application.yml` of the current stage through
`sensitive_variables.tf` just like other highly sensitive data. 

```shell
[application.yml]
...
tweet:
  consumerkey: ${vcap.services.tweet.credentials.consumerkey}
  consumersecret: ${vcap.services.tweet.credentials.consumersecret}
  oauthtoken: ${vcap.services.tweet.credentials.oauthtoken}
  oauthtokensecret: ${vcap.services.tweet.credentials.oauthtokensecret}
  ...
```

Create your `oauthtoken` and `oauthtokensecret` by following the three steps of the Postman
Twitter examples: [Twitter OAuth 1.0a flow test](https://www.postman.com/twitter/workspace/twitter-s-public-workspace/request/9956214-5bd6ebb1-9d79-4456-a9a6-22ead4a41625).
1. step `oauth/request_token`: 

Execute the request with your consumer key and consumer secret from your Developer Account. 
An `OAUTH_TOKEN_FROM_STEP1` and `OAUTH_TOKEN_SECRET_FROM_STEP1` will be returned.

2. step `oauth/authorize`: 

Visit `https://api.twitter.com/oauth/authorize?oauth_token={OAUTH_TOKEN_FROM_STEP1}&oauth_token_secret={OAUTH_TOKEN_SECRET_FROM_STEP1}&oauth_callback_confirmed=true` with `OAUTH_TOKEN_FROM_STEP1` and `OAUTH_TOKEN_SECRET_FROM_STEP1` from the first step,
and authenticate your app.

After being redirected to X, open the network, and copy the values for `oauth_token` as `OAUTH_TOKEN_FROM_STEP2`
and `oauth_token` as `OAUTH_VERIFIER_FROM_STEP2` from this GET request
```shell
GET 'http://twitter.com/?oauth_token={OAUTH_TOKEN_FROM_STEP2}&oauth_verifier={OAUTH_VERIFIER_FROM_STEP2}`'
```

3. step `oauth/access_token`:

Insert the `OAUTH_TOKEN_FROM_STEP2` and `OAUTH_VERIFIER_FROM_STEP2` from step 2 into the third 
request (If you are using Postman like
the linked Twitter example, select `No Auth` instead of `OAuth 1.0`).
```shell
POST 'https://api.twitter.com/?oauth_token={OAUTH_TOKEN_FROM_STEP2}&oauth_verifier={OAUTH_VERIFIER_FROM_STEP2}' 
```

Add the returned values for `oauth_token` and `oauth_token_secret` from step 3 to the `sensitive_variables.tf`.

For further details also see [Authentication OAuth FAQ](https://developer.twitter.com/en/docs/authentication/faq).

# Big Thanks 

Continuous Integration Platform provided by [Github Actions][GithubActions]

[Node.js]: https://nodejs.org/
[NVM]: https://github.com/creationix/nvm
[SDKMAN!]: http://sdkman.io/install.html
[GithubActions]: https://github.com/dzhw/metadatamanagement/actions
[GnuWin32]: http://gnuwin32.sourceforge.net/packages/patch.htm

[![forthebadge](http://forthebadge.com/images/badges/built-by-developers.svg)](http://forthebadge.com)  [![forthebadge](https://forthebadge.com/images/badges/built-with-science.svg)](https://forthebadge.com)
 [![forthebadge](https://forthebadge.com/images/badges/60-percent-of-the-time-works-every-time.svg)](https://forthebadge.com) [![forthebadge](http://forthebadge.com/images/badges/uses-badges.svg)](http://forthebadge.com) [![forthebadge](https://forthebadge.com/images/badges/makes-people-smile.svg)](https://forthebadge.com)
