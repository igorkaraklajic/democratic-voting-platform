# Backend Template for SE PR Group Phase

## How to run it

### Start the backend
`mvn spring-boot:run`

### Start the backend with test data
If the database is not clean, the test data won't be inserted.

`mvn spring-boot:run -Dspring-boot.run.profiles=generateData`

## Logging convention

Use this logger declaration in every class that logs:

`private static final Logger log = LoggerFactory.getLogger(ClassName.class);`

Log levels:
- `ERROR`: unexpected technical failures that prevent a request, scheduled job, or integration from completing. Include the exception object
- `WARN`: expected but suspicious or rejected client/user states, for example failed validation, bad credentials, permission denial, or malformed authorization
- `INFO`: successful business-relevant state changes, for example account registration, login, password change, election start/stop, and successful ballot submission
- `DEBUG`: diagnostic branch details that help reproduce failures without exposing secrets
- `TRACE`: method entry logging. Log each relevant backend method once and keep parameters sanitized
