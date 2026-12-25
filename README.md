# JustApply

A local web app that helps you write an honest, targeted CV with AI, for jobs in France and Canada.

1. **Library:** tell each experience in your own words. The AI extracts facts and asks what is missing. You confirm what is true.
   To start faster, import an existing CV (PDF, Word or text): the AI splits it into experiences for you to correct and add.
2. **Apply:** give the link and text of a job ad, and see what your facts cover, partly cover or do not cover. Choose what
   the website asks for: a CV, text boxes, or both. The app remembers it for the next job on that website.
3. **CV:** the AI drafts from confirmed facts only. Lines with an unknown number, tool or source are flagged for you to check.
4. **Form answers:** for websites with their own boxes (mission description, keywords...), get text to copy into each one,
   within its character limit.
5. **Learn from your changes:** when you correct a CV or an answer by hand, the AI looks for new facts in it. Those you confirm
   are used in your next applications.

Built with Java 21, Spring Boot and SQLite. The interface is plain HTML, CSS and JavaScript, with no build step.

## Run it

Needs Java 21 or later.

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Then open http://localhost:8765. Set `PORT` to use another port.

## Connect an AI (optional)

- **No setup:** choose "Use my own chat", copy the prompt into any assistant, and paste its answer back.
- **Claude API, or an OpenAI-compatible server such as Ollama:** copy `.env.example` to `.env`, fill it in, and restart.

The AI proposes facts with a quote from your own text. The app checks that the quote exists, and nothing counts until
you confirm it.

## Your data

Everything is stored in `data/justapply.db` on your computer. Git ignores it, along with `.env`.
The app only accepts connections from the computer it runs on.

Your name and contact details are not added to prompts. Emails, phone numbers and the name in your profile are removed from
an imported CV, but an address is not recognised: read the text before sending it. Your experiences and the job ad are, so anything you write there reaches the AI
you use. In **Profile**, list client names to replace before a prompt leaves the app.

The checks catch unknown numbers, names and tools. They cannot catch every exaggeration, so read each line before you
send a CV.

## Develop

Run the tests with `./mvnw verify`. Each feature has its own package in `src/main/java`, its own script in
`src/main/resources/static/js` and its own database migration in `src/main/resources/db/migration`.

## License

MIT
