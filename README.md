# JustApply

A local web app that helps you write an honest, targeted CV with AI, for jobs in France and Canada.

Built with Java 21, Spring Boot and SQLite. The interface is plain HTML, CSS and JavaScript, with no build step.

## Run it

Needs Java 21 or later.

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Then open http://localhost:8765. Set `PORT` to use another port.

## Your data

Everything is stored in `data/justapply.db` on your computer. Git ignores it, along with `.env`.
The app only accepts connections from the computer it runs on.

## Develop

Run the tests with `./mvnw verify`. Each feature has its own package in `src/main/java`, its own script in
`src/main/resources/static/js` and its own database migration in `src/main/resources/db/migration`.

## License

MIT
