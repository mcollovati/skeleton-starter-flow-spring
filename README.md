# Uploads get 403 when the servlet is mapped to `/*`

A small Spring MVC app without Spring Boot. It uses `VaadinMVCWebAppInitializer`, Spring Security
with `VaadinSecurityConfigurer`, and one public view with an upload.

With the default root mapping, every upload gets a 403. The CSRF filter blocks the request.

## Manual test

You need Java 21 or newer and a free port 8080. The command starts Tomcat, no installation is
needed.

1. Start the app:

   ```
   mvn package cargo:run
   ```

2. Open http://localhost:8080/app/ (no login needed) and the network tab of the browser developer
   tools.
3. Click "Upload Files..." and select any small file.
4. The upload component shows "Upload forbidden", and the text below it stays "Nothing uploaded".
   The request `POST /app/VAADIN/dynamic/resource/0/<id>/upload` has the status 403.

Expected: the request has the status 200, and the text shows the name and the size of the file.

### Compare with another mapping

Stop the app with Ctrl+C and start it with Vaadin at `/ui/*`:

```
mvn package cargo:run '-Dwar.jvmargs=-Dvaadin.urlMapping=/ui/*'
```

Open http://localhost:8080/app/ui/ and upload the same file. It works.

## Cause

`VaadinMVCWebAppInitializer` maps the `DispatcherServlet` to `/*`. The servlet path is then empty,
and the path info is `/VAADIN/dynamic/resource/...`. `HandlerHelper.isFrameworkInternalRequest` gets
a path with a leading slash, but the checks for uploads and dynamic resources expect a path without
it. So the request is not excluded from the CSRF check.

## Options

- another port: `-Dwar.port=8081`
- another Flow version: `-Dflow.version=<version>` (default `25.5-SNAPSHOT`)
