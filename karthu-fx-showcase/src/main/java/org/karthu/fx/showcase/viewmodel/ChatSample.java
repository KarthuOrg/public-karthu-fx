package org.karthu.fx.showcase.viewmodel;

import javafx.scene.paint.Color;
import org.karthu.fx.chat.ChatContent;
import org.karthu.fx.chat.ChatFile;
import org.karthu.fx.chat.ChatFileGroup;
import org.karthu.fx.chat.ChatLayout;
import org.karthu.fx.chat.ChatLayout.Folder;
import org.karthu.fx.chat.ChatLine;
import org.karthu.fx.chat.ChatMessage;
import org.karthu.fx.chat.ChatPerson;
import org.karthu.fx.chat.ChatReaction;
import org.karthu.fx.chat.ChatReplyTo;
import org.karthu.fx.chat.ChatRoom;
import org.karthu.fx.chat.ChatRoomKind;
import org.karthu.fx.chat.ChatSaveMode;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The sample the chat page's simulated host starts with: the reader Lena and six others, two of whom chose the colour
 * of their circle, a light and a dark one, their conversations with their messages, files and folders, as a backend
 * would deliver them. Everything is made up and held in memory; the
 * times lie before the host's start.
 * <p>
 * Each room holds its newest messages as the loaded part; of the long room <i>Release 1.1</i> only the newest forty
 * are loaded, the rest wait in {@link #older()} for the view to ask for them. A room's files are complete from the
 * start, of the loaded messages and the others, and the file of a loaded message is the same object in its room's
 * files.
 * <p>
 * Two rooms show a room's state: an invitation of Ben's to his birthday's room, which the reader has not answered
 * yet, and the book club, from which Carl removed the reader. The host gives each its notice; the sample gives them
 * their marks, and some rooms lines of what happened besides the messages.
 * <p>
 * In the school parents' room Anna drops the photos and clips of the school concert, eight files as one group, of
 * which three are there; the host lets the rest arrive one after the other ({@link #arrivingGroup()}). The room's
 * unread count holds the group once, as a backend counts a drop.
 */
final class ChatSample {

    /** How many messages of the long room are loaded at the start. */
    static final int LOADED_OF_LONG_ROOM = 40;

    /** Where the reader saves files, as a host would take it: the home's Downloads folder. */
    static final Path DOWNLOADS = Path.of(System.getProperty("user.home"), "Downloads");

    private final ZonedDateTime start;

    final ChatPerson lena = person("lena", "Lena", true, null);
    /** Anna chose a light colour for her circle, which turns her initials black. */
    final ChatPerson anna = person("anna", "Anna", true, Color.web("#F2C94C"));
    final ChatPerson ben = person("ben", "Ben", true, null);
    final ChatPerson carl = person("carl", "Carl", false, null);
    /** Dora chose a dark colour for her circle, on which her initials stay white. */
    final ChatPerson dora = person("dora", "Dora", true, Color.web("#14365D"));
    final ChatPerson emil = person("emil", "Emil", false, null);
    final ChatPerson frida = person("frida", "Frida", false, null);

    private final List<ChatRoom> rooms = new ArrayList<>();
    /** The room the reader is invited to, and the room the reader was removed from. */
    private ChatRoom invitation;
    private ChatRoom removed;
    private final Map<ChatRoom, List<ChatMessage>> older = new IdentityHashMap<>();
    /** The group of files Anna drops into the school parents' room, of which the first three are there. */
    private ArrivingGroup arrivingGroup;

    /**
     * Builds the sample.
     *
     * @param start the host's start, after every message of the sample
     */
    ChatSample(Instant start) {
        this.start = start.atZone(ZoneId.systemDefault());
        notes();
        anna();
        frida();
        family();
        carl();
        school();
        release();
        ben();
        dora();
        climbing();
        emil();
        birthday();
        books();
    }

    /** The others, the reader left out, in the order of their ids. */
    List<ChatPerson> others() {
        return List.of(anna, ben, carl, dora, emil, frida);
    }

    /** The rooms, in the order a backend lists them. */
    List<ChatRoom> rooms() {
        return rooms;
    }

    /** The room the reader is invited to and has not answered yet. */
    ChatRoom invitation() {
        return invitation;
    }

    /** The room someone removed the reader from. */
    ChatRoom removed() {
        return removed;
    }

    /** The group of files another member drops, of which the first files are there and the rest on their way. */
    ArrivingGroup arrivingGroup() {
        return arrivingGroup;
    }

    /** The messages of each room that are not loaded yet, oldest first; empty for a room loaded whole. */
    Map<ChatRoom, List<ChatMessage>> older() {
        return older;
    }

    /**
     * The reader's folders as a host stored them: loose conversations first, a family folder with a school folder
     * inside, a work folder, and a folded hobbies folder. Emil's conversation is not named: it shows at the top level.
     */
    ChatLayout layout() {
        return new ChatLayout(List.of(
                new ChatLayout.Room("notes"),
                new ChatLayout.Room("anna"),
                new ChatLayout.Room("frida"),
                new ChatLayout.Room("birthday"),
                new Folder("Family", true, List.of(
                        new ChatLayout.Room("family"),
                        new ChatLayout.Room("carl"),
                        new Folder("School", true, List.of(new ChatLayout.Room("school"))))),
                new Folder("Work", true, List.of(
                        new ChatLayout.Room("release"),
                        new ChatLayout.Room("ben"),
                        new ChatLayout.Room("dora"))),
                new Folder("Hobbies", false, List.of(new ChatLayout.Room("climbing"))),
                new ChatLayout.Room("books")));
    }

    // --- The rooms -------------------------------------------------------------------------------------------------

    private void notes() {
        Conversation notes = new Conversation(new ChatRoom("notes", ChatRoomKind.PERSONAL, "Notes"), lena);
        notes.text(lena, at(6, 21, 4), """
                Things to bring on Saturday:

                - [x] climbing shoes
                - [ ] chalk bag
                - [ ] the **long** rope (60 m)""");
        notes.text(lena, at(3, 8, 12), "Ask Carl about the router: the *guest* network drops every evening.");
        notes.text(lena, at(1, 19, 40), """
                A template for the release notes:

                ```markdown
                ## [1.1.0] - date

                ### Added

                - one short bullet per change
                ```""");
        notes.text(lena, minutesAgo(95), "Read later: [the release guide](https://example.org/releasing)");
        notes.load(0);
    }

    private void anna() {
        Conversation anna = new Conversation(direct("anna", this.anna), this.anna);
        anna.text(this.anna, at(9, 9, 12), "Do you still have the customer list? I can't find it anywhere.");
        anna.file(lena, at(9, 9, 20), "customers-2026-11.xlsx", 482_133,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", null);
        anna.text(this.anna, at(9, 9, 21), "Thank you!");
        anna.file(this.anna, at(6, 14, 2), "contract-draft-v2.docx", 1_204_877,
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "Could you look it over by Friday? Mostly **§ 4 Liability**.");
        anna.text(lena, at(6, 16, 40), "Will do, I'll get back to you tomorrow.");
        ChatMessage points = anna.text(lena, at(5, 10, 2), """
                Read it. Three points:

                1. § 4 caps the liability at **one** year's fees, fine.
                2. § 7 names the wrong court.
                3. The annex is missing.

                | Paragraph | Change | Who |
                |---|---|---|
                | § 4 | none | - |
                | § 7 | Zürich, not Bern | Anna |
                | Annex | attach the price list | Lena |""");
        points.getReactions().put(this.anna, ChatReaction.THUMBS_UP);
        anna.text(this.anna, at(5, 10, 9), "Perfect, I'll fix § 7. Can you send me the price list?")
                .setReplyTo(new ChatReplyTo(points.getNumber(), null));
        anna.file(lena, at(5, 10, 30), "price-list-2027.pdf", 245_760, "application/pdf", null);
        ChatMessage signed = anna.text(this.anna, minutesAgo(48), "The signed contract is back :)");
        // Both reacted: Anna first, then the reader, who shows first in the chip's tooltip all the same.
        signed.getReactions().put(this.anna, ChatReaction.HEART);
        signed.getReactions().put(lena, ChatReaction.HEART);
        anna.file(this.anna, minutesAgo(47), "contract-signed.pdf", 3_481_002, "application/pdf",
                "Here it is, with the annex.");
        anna.load(2);
    }

    private void frida() {
        Conversation frida = new Conversation(direct("frida", this.frida), this.frida);
        frida.text(lena, at(4, 18, 30), "Are we still on for Emil's birthday on the 19th?");
        frida.text(this.frida, at(4, 18, 41), "Yes! I'll bake, you bring the candles?");
        frida.text(lena, at(4, 18, 42), "Deal.");
        frida.text(this.frida, minutesAgo(130), "Small change: we start at **three**, not four.");
        frida.text(this.frida, minutesAgo(129), "And Carl brings the games.");
        frida.text(this.frida, minutesAgo(30), "Do you know if Emil still likes chocolate cake? 🙂");
        frida.load(3);
    }

    private void family() {
        Conversation family = new Conversation(group("family", "Family", lena, anna, carl, emil, frida), lena);
        ChatMessage unreadable = family.text(emil, at(12, 20, 15), null);
        unreadable.setVerified(false);
        ChatMessage christmas = family.text(carl, at(8, 19, 2),
                "Who is coming for Christmas? I need to know for the table.");
        family.text(anna, at(8, 19, 10), "Ben and I, from the 23rd.")
                .setReplyTo(new ChatReplyTo(christmas.getNumber(), null));
        family.text(frida, at(8, 19, 30), "Me too, with the kids.");
        ChatMessage plan = family.text(lena, at(8, 20, 1), """
                Here is the plan so far:

                | Day | Who cooks | What |
                |---|---|---|
                | 24th | Carl | fondue |
                | 25th | Lena | roast and red cabbage |
                | 26th | everyone | leftovers |""");
        plan.getReactions().put(carl, ChatReaction.HEART);
        plan.getReactions().put(anna, ChatReaction.HEART);
        plan.getReactions().put(frida, ChatReaction.THUMBS_UP);
        plan.getReactions().put(emil, ChatReaction.THUMBS_DOWN);
        family.file(frida, at(7, 11, 0), "garden-snow.jpg", 3_412_880, "image/jpeg", "The garden this morning ❄");
        ChatMessage deleted = family.text(frida, at(7, 11, 2), "Wrong picture, sorry.");
        deleted.setDeletedAt(at(7, 11, 3));
        family.file(emil, at(3, 21, 15), "summer-holiday-2026.mp4", 1_412_000_000L, "video/mp4",
                "The holiday video, finally cut. It is large, save it over the wifi.");
        family.text(carl, minutesAgo(200), "Great video, Emil!");
        family.text(anna, minutesAgo(120), "Who takes the train on the 23rd? We could share a taxi.");
        ChatMessage train = family.text(frida, minutesAgo(65), "We do, the 10:12 from Basel.");
        train.setNote("Frida's clock was 25 minutes ahead of the server's when she sent this.");
        train.getReactions().put(anna, ChatReaction.THUMBS_UP);
        train.getReactions().put(lena, ChatReaction.THUMBS_UP);
        train.getReactions().put(carl, ChatReaction.HEART);
        family.text(emil, minutesAgo(12), "I'll pick you up at the station.");
        family.load(4);
        ChatLine renamed = new ChatLine(at(8, 18, 55), "Carl renamed the room to Family");
        renamed.setNote("The room was called Christmas before.");
        family.room.getLines().addAll(new ChatLine(at(12, 20, 0), "Anna added Emil"), renamed);
    }

    private void carl() {
        Conversation carl = new Conversation(direct("carl", this.carl), this.carl);
        carl.text(lena, at(3, 8, 20), "Our guest network drops every evening. Any idea?");
        ChatMessage answer = carl.text(this.carl, at(3, 9, 5), """
                Probably the lease time. Check it on the router:

                ```bash
                ssh admin@192.168.1.1 'uci show dhcp.guest' | grep leasetime
                # set it to a day and restart
                uci set dhcp.guest.leasetime='24h' && uci commit dhcp && /etc/init.d/dnsmasq restart
                ```""");
        answer.setVerified(false);
        answer.setVerificationNote("No device Carl confirmed signed this message.");
        carl.text(lena, at(3, 9, 30), "That was it, thanks!");
        carl.secret(this.carl, at(3, 9, 32), "WLAN Gast", "Gartenhaus-Kirsche-2026!");
        carl.secret(this.carl, at(3, 9, 34), null, """
                {
                  "router": "192.168.1.1",
                  "user": "admin",
                  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhZG1pbiJ9.Qm9vdHN0cmFw"
                }""");
        carl.text(this.carl, minutesAgo(18), "Can you bring my drill back on Sunday?");
        carl.load(1);
    }

    private void school() {
        ChatRoom room = group("school", "School parents", lena, anna, dora, frida);
        Conversation school = new Conversation(room, lena);
        school.text(dora, at(10, 7, 45), "The trip to the museum is on **Thursday the 17th**. Please sign the form.");
        school.file(dora, at(10, 7, 46), "museum-trip-consent.pdf", 98_304, "application/pdf", null);
        school.text(frida, at(10, 8, 3), "Signed and back in the bag.");
        school.text(anna, at(9, 12, 30), "Does anyone know whether they need a packed lunch?");
        school.text(dora, at(9, 12, 41), "Yes, and a drink. The museum café is closed.");
        school.text(lena, at(2, 20, 10), "Thanks for organising, Dora!");
        school.text(anna, at(1, 21, 5), "I'll send the photos and clips of the concert tomorrow.");
        // Anna drops eight files at once: three photos are there, the clips are on their way, one after the other.
        ChatFileGroup concert = new ChatFileGroup("anna-concert", 8);
        for (int number = 1; number <= 3; number++) {
            school.groupedFile(anna, minutesAgo(9 - number), "concert-0" + number + ".jpg",
                    3_400_000 + 300_000L * number, "image/jpeg", concert);
        }
        school.load(1);
        arrivingGroup = new ArrivingGroup(room, anna, concert,
                List.of("concert-04.mp4", "concert-05.mp4", "concert-06.mp4", "concert-07.mp4", "concert-08.mp4"),
                150_000_000, "video/mp4");
    }

    private void release() {
        ChatRoom room = group("release", "Release 1.1", lena, ben, carl, dora);
        room.setSaveMode(ChatSaveMode.FOLDER);
        room.setSaveFolder(DOWNLOADS.resolve("Release 1.1"));
        Conversation release = new Conversation(room, lena);
        // A history of about three months: talk about builds and tickets, code now and then, and files.
        List<ChatPerson> writers = List.of(ben, carl, dora, lena, ben, dora, carl, ben);
        int history = 290;
        for (int index = 0; index < history; index++) {
            Instant when = start.toInstant().minus(Duration.ofDays(2)).minus(Duration.ofHours(7L * (history - index)));
            ChatPerson writer = writers.get(index % writers.size());
            if (index % 23 == 5) {
                release.text(writer, when, CODE.get((index / 23) % CODE.size()));
            } else if (index % 17 == 3) {
                FileSample file = FILES.get((index / 17) % FILES.size());
                release.file(writer, when, file.name(index), file.size(), file.type(), null);
            } else {
                release.text(writer, when, TALK.get(index % TALK.size()).formatted(400 + index));
            }
        }
        release.text(ben, at(1, 9, 0), "RC2 is on **Maven Central**. Please test!");
        release.file(ben, at(1, 9, 1), "karthu-fx-1.1.0-RC2.zip", 48_300_000, "application/zip", null);
        release.file(ben, at(1, 9, 1), "showcase-1.1.0-RC2.msi", 96_700_000, "application/x-msi", null);
        release.file(ben, at(1, 9, 2), "test-plan-rc2.pdf", 9_100_000, "application/pdf",
                "The test plan: one line per component.");
        release.text(dora, at(1, 9, 30), "I'll take the form inputs and the side bar.");
        release.text(carl, at(1, 10, 5), """
                The release job, for the record:

                ```yaml
                release:
                  needs: [verify]
                  steps:
                    - run: mvn -B clean deploy -Prelease
                    - run: gh release create v${VERSION} --notes-file notes.md
                ```""");
        release.text(lena, at(1, 10, 20), "Thanks. I'll check the Markdown view on Windows tonight.");
        ChatMessage found = release.text(ben, minutesAgo(180),
                "Found one: the copy button covers the end of a long code line.");
        release.text(dora, minutesAgo(170), """
                Here's how it looks in the settings:

                ```json
                {
                  "editor.fontSize": 13,
                  "editor.lineNumbers": true,
                  "markdown.fitToContent": true
                }
                ```""");
        release.text(carl, minutesAgo(95), """
                The block keeps room for its button now:

                ```java
                double room = fitToContent ? copyButton.prefWidth(-1) + COPY_GAP : 0;
                code.setPrefWidth(longestLine + room);
                scrollPane.setMaxWidth(code.getPrefWidth() - room);
                ```""");
        release.text(carl, minutesAgo(90), "Fixed on the branch, a *Fixed* line is in the changelog.");
        release.text(ben, minutesAgo(40), "Then RC3 waits for the chat. **Who reviews the chat list?**");
        release.text(dora, minutesAgo(25), "I do, tomorrow morning.");
        release.text(carl, minutesAgo(8), "Pipeline is green: `verify` 4 min 12 s, 2 995 tests.");
        release.load(5);
        List<ChatMessage> notLoaded = release.olderThan(LOADED_OF_LONG_ROOM);
        older.put(room, notLoaded);
        room.setHasOlder(true);
        // Ben's find answers the newest code among the older messages, by its number only, as a server names it: the
        // quote fills in once the page that holds the code is loaded.
        found.setReplyTo(new ChatReplyTo(notLoaded.reversed().stream()
                .filter(message -> message.getContent() instanceof ChatContent.Text text
                        && text.markdown().contains("```"))
                .findFirst().orElseThrow().getNumber(), null));
    }

    private void ben() {
        Conversation ben = new Conversation(direct("ben", this.ben), this.ben);
        ben.text(this.ben, at(5, 16, 0), """
                The deploy on the Windows build agent, if you need it:

                ```powershell
                $version = (Select-Xml -Path pom.xml -XPath '//*[local-name()="version"]').Node.InnerText
                Get-ChildItem target\\*.msi | Copy-Item -Destination "\\\\share\\releases\\$version"
                Write-Host "Copied $version"
                ```""");
        ben.text(lena, at(5, 16, 10), "Thanks! And the log of last night's run?");
        ben.file(this.ben, at(5, 16, 12), "build-agent.log", 18_204, "text/plain", null);
        ben.text(lena, at(5, 16, 20), "Got it.");
        ben.load(0);
    }

    private void dora() {
        Conversation dora = new Conversation(direct("dora", this.dora), this.dora);
        dora.text(this.dora, at(2, 17, 5), "Coffee tomorrow before the review?");
        dora.text(lena, at(2, 17, 6), "Yes, 8:30 at the usual place.");
        dora.text(this.dora, at(1, 15, 12), """
                And the query for the review, the rooms with the most messages this month:

                ```sql
                SELECT room, COUNT(*) AS messages, MAX(sent_at) AS last
                  FROM message
                 WHERE sent_at > CURRENT_DATE - INTERVAL '30' DAY
                 GROUP BY room
                 ORDER BY messages DESC;
                ```""");
        dora.load(0);
    }

    private void climbing() {
        Conversation climbing = new Conversation(
                group("climbing", "Climbing club", lena, anna, ben, carl, dora, emil, frida), lena);
        climbing.text(ben, at(6, 18, 0), "Saturday session as usual, 10:00 at the gym. Who drives?");
        climbing.text(lena, at(6, 18, 5), """
                | Car | Seats | From |
                |---|---|---|
                | Lena | 3 | Oerlikon |
                | Carl | 4 | Wipkingen |""");
        climbing.file(dora, at(5, 9, 20), "route-grades-winter.csv", 4_310, "text/csv", null);
        for (int index = 0; index < 12; index++) {
            ChatPerson writer = List.of(anna, ben, carl, dora, emil, frida).get(index % 6);
            climbing.text(writer, minutesAgo(360 - 25 * index), CLIMBING.get(index % CLIMBING.size()));
        }
        climbing.load(12);
    }

    private void emil() {
        // Registered and confirmed, but nobody wrote yet: the conversation is there all the same.
        Conversation emil = new Conversation(direct("emil", this.emil), this.emil);
        emil.load(0);
    }

    private void birthday() {
        // Ben invited the reader; until the reader answers, the room shows its lines and the invitation only.
        ChatRoom room = group("birthday", "Ben's birthday", ben, anna, dora);
        Conversation birthday = new Conversation(room, lena);
        birthday.load(0);
        room.getLines().addAll(
                new ChatLine(at(1, 17, 40), "Ben made the room"),
                new ChatLine(at(1, 17, 42), "Ben invited Anna and Dora"),
                new ChatLine(minutesAgo(30), "Ben invited Lena"));
        room.setMark("Invitation");
        invitation = room;
    }

    private void books() {
        // Carl removed the reader: the room keeps what was written, and the reader writes no more.
        ChatRoom room = group("books", "Book club", carl, frida);
        Conversation books = new Conversation(room, lena);
        books.text(frida, at(20, 19, 0), "Next month: *The Remains of the Day*?");
        books.text(lena, at(20, 19, 12), "Yes! I have it on the shelf.");
        books.text(carl, at(19, 8, 30), "Agreed. We meet on the 14th at mine.");
        books.load(0);
        room.getLines().addAll(
                new ChatLine(at(21, 18, 0), "Frida made the room"),
                new ChatLine(at(4, 10, 0), "Carl removed Lena"));
        room.setMark("Removed");
        removed = room;
    }

    // --- Building blocks -------------------------------------------------------------------------------------------

    /** What the long room's people say, with a number filled in. */
    private static final List<String> TALK = List.of(
            "Build #%d is green.",
            "Ticket %d is merged, thanks for the review.",
            "Can someone look at #%d? It only fails on Windows.",
            "I'll take #%d.",
            "Done with #%d, the screenshots are in the ticket.",
            "Short call at 2 about #%d?",
            "The **nightly** run %d took twice as long. Disk full again?",
            "Reverted #%d, it broke the side bar's focus.",
            "Release notes for #%d are in the *Unreleased* section.",
            "#%d needs a test for the light scheme too.");

    /** Code the long room's people share, in the languages the chat view colours. */
    private static final List<String> CODE = List.of(
            """
            The fix for the focus:

            ```java
            sideBar.selectedTabProperty().addListener((observable, before, tab) -> {
                if (tab != null && tab.getContent() instanceof SideBarContent content) {
                    content.focusContent();
                }
            });
            ```""",
            """
            The query for the slow report:

            ```sql
            SELECT room, COUNT(*) AS messages, MAX(sent_at) AS last
              FROM message
             WHERE sent_at > CURRENT_DATE - INTERVAL '30' DAY
             GROUP BY room
             ORDER BY messages DESC;
            ```""",
            """
            ```xml
            <plugin>
                <artifactId>maven-javadoc-plugin</artifactId>
                <configuration>
                    <doclint>all</doclint>
                    <failOnWarnings>true</failOnWarnings>
                </configuration>
            </plugin>
            ```""",
            """
            How I start the showcase on Linux:

            ```bash
            mvn -q clean install -DskipTests
            mvn javafx:run -pl karthu-fx-showcase
            ```""",
            """
            ```json
            {"room": "release", "unread": 5, "hasOlder": true}
            ```""");

    /** The files the long room's people share now and then, a name with a number filled in. */
    private static final List<FileSample> FILES = List.of(
            new FileSample("screenshot-%d.png", 412_330, "image/png"),
            new FileSample("test-report-%d.pdf", 1_830_400, "application/pdf"),
            new FileSample("heap-dump-%d.zip", 212_000_000, "application/zip"),
            new FileSample("notes-%d.txt", 2_140, "text/plain"));

    /** What the climbing club writes on the day. */
    private static final List<String> CLIMBING = List.of(
            "I'm in.",
            "Running late, start without me.",
            "Who has a spare harness?",
            "The new **orange** route in the cave is hard.",
            "Coffee after?",
            "See [the gym's opening hours](https://example.org/gym) for the holidays.");

    /**
     * A group of files another member drops into a room, of which the first files are there as messages: the files
     * still to come, in the order they arrive, each of the same size and type.
     *
     * @param room   the room
     * @param sender who drops the files
     * @param group  the group, which every file's message carries
     * @param names  the names of the files still to come
     * @param size   the size of each of them
     * @param type   their type
     */
    record ArrivingGroup(ChatRoom room, ChatPerson sender, ChatFileGroup group, List<String> names, long size,
            String type) {
    }

    /** A sample file of the long room. */
    private record FileSample(String pattern, long size, String type) {

        String name(int number) {
            return pattern.formatted(number);
        }
    }

    /**
     * The messages of one room as they are built, oldest first, numbered from 1, and how many the room loads.
     */
    private final class Conversation {

        private final ChatRoom room;
        private final List<ChatMessage> all = new ArrayList<>();

        Conversation(ChatRoom room, ChatPerson reader) {
            this.room = room;
            if (!room.getMembers().contains(reader)) {
                room.getMembers().add(0, reader);
            }
            rooms.add(room);
        }

        ChatMessage text(ChatPerson author, Instant when, String markdown) {
            ChatMessage message = new ChatMessage(all.size() + 1, author, when, content(markdown));
            all.add(message);
            return message;
        }

        ChatMessage secret(ChatPerson author, Instant when, String label, String value) {
            ChatMessage message = new ChatMessage(all.size() + 1, author, when, new ChatContent.Secret(label, value));
            all.add(message);
            return message;
        }

        ChatMessage file(ChatPerson author, Instant when, String name, long size, String type, String markdown) {
            ChatFile file = new ChatFile(name, size, type, author, when);
            ChatMessage message = new ChatMessage(all.size() + 1, author, when, content(markdown), file);
            all.add(message);
            return message;
        }

        /** A message of a file sent together with others, of their group, without a text. */
        ChatMessage groupedFile(ChatPerson author, Instant when, String name, long size, String type,
                ChatFileGroup group) {
            ChatFile file = new ChatFile(name, size, type, author, when, group);
            ChatMessage message = new ChatMessage(all.size() + 1, author, when, null, file);
            all.add(message);
            return message;
        }

        /**
         * Loads the room whole: every message into the room, every file of a message not deleted into its files, and
         * the unread count.
         */
        void load(int unread) {
            room.getMessages().setAll(all);
            for (ChatMessage message : all) {
                if (message.getFile() != null && message.getDeletedAt() == null) {
                    room.getFiles().add(message.getFile());
                }
            }
            room.setUnreadCount(unread);
        }

        /** Keeps only the newest messages loaded and returns the older ones, oldest first. */
        List<ChatMessage> olderThan(int loaded) {
            int from = all.size() - loaded;
            room.getMessages().setAll(all.subList(from, all.size()));
            return new ArrayList<>(all.subList(0, from));
        }
    }

    /** A message's content of a Markdown text; null for none, a message the device cannot read or a bare file. */
    private static ChatContent content(String markdown) {
        return markdown == null ? null : new ChatContent.Text(markdown);
    }

    /** A person, online or not, with the colour she chose for her circle, null for the automatic colour. */
    private static ChatPerson person(String id, String displayName, boolean online, Color colour) {
        ChatPerson person = new ChatPerson(id, displayName);
        person.setOnline(online);
        person.setColor(colour);
        return person;
    }

    /** A direct conversation with one person, titled by their display name. */
    private ChatRoom direct(String id, ChatPerson other) {
        ChatRoom room = new ChatRoom(id, ChatRoomKind.DIRECT, other.getDisplayName());
        room.getMembers().setAll(lena, other);
        return room;
    }

    private static ChatRoom group(String id, String title, ChatPerson... members) {
        ChatRoom room = new ChatRoom(id, ChatRoomKind.GROUP, title);
        room.getMembers().setAll(members);
        return room;
    }

    /** A time some days before the start, at a time of day. */
    private Instant at(int daysAgo, int hour, int minute) {
        return start.minusDays(daysAgo).with(LocalTime.of(hour, minute)).toInstant();
    }

    /** A time some minutes before the start. */
    private Instant minutesAgo(int minutes) {
        return start.minusMinutes(minutes).toInstant();
    }
}
