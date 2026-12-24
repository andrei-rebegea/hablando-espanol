#!/usr/bin/env python3
"""Takes the README screenshots from a temporary installation with an invented learner.

Usage: scripts/take-screenshots.py <application.jar> [output folder]

Needs Podman, Google Chrome and Ollama with the configured model. The database is a throw-away container on its own
port, so a running installation and its data are never touched. The learner does real drills through the pages; only
the dates are moved into the past afterwards.
"""
import html
import http.cookiejar
import re
import subprocess
import sys
import tempfile
import time
import unicodedata
import urllib.error
import urllib.parse
import urllib.request
from datetime import date, timedelta
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DB_PORT, PORT, CONTAINER = 55433, 8097, "hablando-screenshots"
BASE = f"http://localhost:{PORT}"
LESSONS = ["a2-01", "a2-02", "a2-03", "a2-04", "a2-05", "a2-06"]
SENTENCES = ["Todos los domingos mi abuela prepara una sopa muy rica.",
             "Los niños dormieron toda la noche.",
             "Mi casa es en el centro y tengo un cocina muy grande."]
QUESTION = "Cum se zice „ajunsesem”?"
SIZES = {"lesson": 900, "questions": 900, "drill": 760, "writing": 700, "progress": 900}

browser = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(http.cookiejar.CookieJar()))


def get(path):
    return browser.open(BASE + path, timeout=90).read().decode()


def post(path, htmx=False, **fields):
    """With htmx the answer is only the changed part of the page, as in the browser."""
    request = urllib.request.Request(BASE + path, urllib.parse.urlencode(fields).encode(),
                                     {"HX-Request": "true"} if htmx else {})
    return browser.open(request, timeout=90).read().decode()


def sql(statement):
    subprocess.run(["podman", "exec", CONTAINER, "psql", "-U", "hablando", "-v", "ON_ERROR_STOP=1", "-qc", statement],
                   check=True)


def current_sentence(page):
    """The sentence of the exercise on the page, without the answer; None when the drill is finished."""
    prompt = re.search(r'<p class="prompt big".*?</p>', page, re.S)
    return html.unescape(re.sub(r"<[^>]+>|\s+", "", prompt.group())) if prompt else None


def last_expected(page):
    """The right form of the last answer, from its feedback; None when the answer was right."""
    last = re.findall(r'<li class="answer .*?</li>', page, re.S)[-1]
    if 'class="answer correct"' in last:
        return None
    feedback = html.unescape(re.sub(r"<[^>]+>", "", last.split('class="feedback"', 1)[1]))
    return re.search(r"(?:Corect|Aici se cere): (.+)", feedback).group(1).strip()


def drill(lesson, known, stop_after=99, slips=()):
    """Answers a drill with what earlier rounds showed; a slip is a mistake made on purpose."""
    page = get(f"/lessons/{lesson}/drill?again=true")
    for number in range(stop_after):
        sentence = current_sentence(page)
        if sentence is None:
            break
        answer = known.get(sentence, "x")
        if number in slips and answer != "x":
            plain = "".join(c for c in unicodedata.normalize("NFD", answer) if not unicodedata.combining(c))
            answer = plain if plain != answer else answer + "s"
        page = post(f"/lessons/{lesson}/drill/answer", htmx=True, answer=answer)
        right = last_expected(page)
        if right:
            known[sentence] = right


def save(name, page, folder, work):
    css = get(re.search(r'href="(/css/app[^"]*)"', page).group(1))
    page = re.sub(r"<link[^>]*>|<script.*?</script>", "", page, flags=re.S).replace("</head>", f"<style>{css}</style></head>")
    source = work / f"{name}.html"
    source.write_text(page)
    subprocess.run(["google-chrome", "--headless", "--disable-gpu", "--hide-scrollbars", f"--user-data-dir={work}/chrome",
                    "--force-device-scale-factor=1.5", f"--window-size=1280,{SIZES[name]}",
                    f"--screenshot={folder / (name + '.png')}", source.as_uri()], check=True, capture_output=True)


def wait_for(ready, seconds, what):
    end = time.time() + seconds
    while not ready():
        if time.time() > end:
            raise SystemExit(f"{what} did not start")
        time.sleep(0.5)


def answers():
    try:
        return browser.open(BASE + "/", timeout=5).status == 200
    except (urllib.error.URLError, ConnectionError):
        return False


def main(jar, folder):
    folder.mkdir(parents=True, exist_ok=True)
    subprocess.run(["podman", "run", "-d", "--rm", "--name", CONTAINER, "-e", "POSTGRES_DB=hablando", "-e",
                    "POSTGRES_USER=hablando", "-e", "POSTGRES_PASSWORD=hablando", "-p", f"127.0.0.1:{DB_PORT}:5432",
                    "docker.io/pgvector/pgvector:pg18"], check=True, stdout=subprocess.DEVNULL)
    app = None
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as tmp:
        work = Path(tmp)
        try:
            wait_for(lambda: subprocess.run(["podman", "exec", CONTAINER, "pg_isready", "-h", "127.0.0.1", "-U", "hablando"],
                                            capture_output=True).returncode == 0, 40, "The database")
            with open(work / "app.log", "w") as log:
                app = subprocess.Popen(["java", "-jar", str(jar), f"--server.port={PORT}",
                                        f"--spring.datasource.url=jdbc:postgresql://localhost:{DB_PORT}/hablando"],
                                       stdout=log, stderr=log)
            wait_for(answers, 60, "The application")
            post("/profiles/new", name="Elena", currentLevel="A2", targetLevel="B2",
                 targetDate=date.today() + timedelta(days=540), castilian="on", _castilian="on")

            known = {}
            for i, lesson in enumerate(LESSONS):
                for _ in range(3):              # rounds that only find out the answers
                    drill(lesson, known)
                sql(f"DELETE FROM drill_answer WHERE lesson_id = '{lesson}';"
                    f"DELETE FROM lesson_session WHERE lesson_id = '{lesson}'")
                drill(lesson, known, slips=(4, 9 + i % 3))
                days = 2 * (len(LESSONS) - 1 - i)
                sql(f"UPDATE drill_answer SET answered_at = answered_at - interval '{days} days' WHERE lesson_id = '{lesson}';"
                    f"UPDATE lesson_session SET started_at = started_at - interval '{days} days',"
                    f" finished_at = finished_at - interval '{days} days' WHERE lesson_id = '{lesson}'")

            save("progress", get("/progress"), folder, work)
            save("lesson", get("/lessons/a2-04"), folder, work)
            drill("a2-01", known, stop_after=6, slips=(1, 4))
            save("drill", get("/lessons/a2-01/drill"), folder, work)
            for sentence in SENTENCES:
                page = post("/lessons/a2-01/writing", text=sentence)
            save("writing", page, folder, work)
            answer = post("/questions", text=QUESTION)
            save("questions", answer, folder, work)
            if "modelul AI nu răspunde" in page + answer:
                raise SystemExit("The model did not answer: the writing or questions screenshot is incomplete")
        finally:
            if app:
                app.terminate()
                app.wait(20)
            subprocess.run(["podman", "stop", "-t", "2", CONTAINER], stdout=subprocess.DEVNULL)


if __name__ == "__main__":
    if len(sys.argv) not in (2, 3):
        raise SystemExit(__doc__)
    main(Path(sys.argv[1]).resolve(), Path(sys.argv[2]).resolve() if len(sys.argv) == 3 else ROOT / "docs/images")
