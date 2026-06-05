(function () {
    const messages = document.getElementById("messages");
    const form = document.getElementById("chat-form");
    const input = document.getElementById("question");
    const sendButton = document.getElementById("send");
    const suggestions = document.getElementById("suggestions");

    // Add a message bubble to the chat. Returns the bubble element so we can update it.
    function addMessage(role, text) {
        const wrap = document.createElement("div");
        wrap.className = "message " + role;
        const bubble = document.createElement("div");
        bubble.className = "bubble";
        bubble.textContent = text;
        wrap.appendChild(bubble);
        messages.appendChild(wrap);
        messages.scrollTop = messages.scrollHeight;
        return { wrap, bubble };
    }

    // Render the list of source articles under an answer.
    function addSources(bubble, sources) {
        if (!sources || sources.length === 0) {
            return;
        }
        const box = document.createElement("div");
        box.className = "sources";
        box.innerHTML = "<h4>Sources</h4>";
        sources.forEach(function (s) {
            const row = document.createElement("div");
            row.className = "source";
            row.innerHTML = "<strong>" + escapeHtml(s.title) + "</strong> — " + escapeHtml(s.excerpt);
            box.appendChild(row);
        });
        bubble.appendChild(box);
        messages.scrollTop = messages.scrollHeight;
    }

    function escapeHtml(str) {
        const div = document.createElement("div");
        div.textContent = str == null ? "" : str;
        return div.innerHTML;
    }

    async function ask(question) {
        addMessage("user", question);
        input.value = "";
        sendButton.disabled = true;

        const thinking = addMessage("assistant", "Thinking…");
        thinking.wrap.classList.add("typing");

        try {
            const res = await fetch("/api/chat", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ question: question })
            });
            if (!res.ok) {
                throw new Error("Request failed with status " + res.status);
            }
            const data = await res.json();
            thinking.wrap.classList.remove("typing");
            thinking.bubble.textContent = data.answer;
            addSources(thinking.bubble, data.sources);
        } catch (err) {
            thinking.wrap.classList.remove("typing");
            thinking.bubble.textContent = "Sorry, something went wrong. Please try again.";
            console.error(err);
        } finally {
            sendButton.disabled = false;
            input.focus();
        }
    }

    form.addEventListener("submit", function (e) {
        e.preventDefault();
        const question = input.value.trim();
        if (question) {
            ask(question);
        }
    });

    // Clicking a suggested question sends it.
    suggestions.addEventListener("click", function (e) {
        if (e.target.classList.contains("chip")) {
            ask(e.target.textContent.trim());
        }
    });
})();
