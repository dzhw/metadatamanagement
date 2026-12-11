# MdmFrontend

This project was generated with [Angular CLI](https://github.com/angular/angular-cli) version 15.0.3 and has since been upgraded to Angular 16. It is a hybrid application: the AngularJS code lives in `src/app/legacy`.

## Development server

Run `npm start` (i.e. `ng serve --proxy-config proxy.conf.json`) for a dev server. Navigate to `http://localhost:4200/`. The application will automatically reload if you change any of the source files. The proxy forwards the API calls to the Spring Boot backend, which must be running on `http://localhost:8080` (see the main README).

## Code scaffolding

Run `ng generate component component-name` to generate a new component. You can also use `ng generate directive|pipe|service|class|guard|interface|enum|module`.

## Build

Run `ng build` to build the project. The Maven build runs `ng build --configuration <dev|test|prod>` and stores the build artifacts in `../src/main/webapp/dist`, from where they are packaged into the backend.

## Running unit tests

Run `ng test` to execute the unit tests via [Karma](https://karma-runner.github.io). Note that frontend unit tests are not part of the CI pipeline.

## Running end-to-end tests

There is no `ng e2e` setup. End-to-end tests were written with the Robot Framework (`../src/test/robotframework`), see the [Robot Framework wiki page](https://github.com/dzhw/metadatamanagement/wiki/Robot-Framework). They are currently not maintained.

## Further help

To get more help on the Angular CLI use `ng help` or go check out the [Angular CLI Overview and Command Reference](https://angular.io/cli) page.
