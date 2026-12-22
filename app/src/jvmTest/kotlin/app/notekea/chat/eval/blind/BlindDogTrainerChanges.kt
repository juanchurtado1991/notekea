package app.notekea.chat.eval.blind

import app.notekea.chat.eval.AgentWideCase.Kind

internal object BlindDogTrainerChanges {
    val all = listOf(
        change(
            "add a 40 lb bag of puppy kibble to my shopping list",
            Kind.DOCUMENT,
            listOf("read", "add_task", "propose"),
            listOf("Shopping List", "puppy kibble")
        ),
        change(
            "set the litter note's status to going home",
            Kind.DOCUMENT,
            listOf("read", "set_property", "propose"),
            listOf("Litter Juniper 2026", "going home")
        ),
        change(
            "tag Walt's note board-and-train",
            Kind.DOCUMENT,
            listOf("read", "add_tag", "propose"),
            listOf("Walt Hendricks", "board-and-train")
        ),
        change(
            "add to Lucy's note that Pip nailed her tunnel intro today",
            Kind.DOCUMENT,
            listOf("read", "append", "propose"),
            listOf("Lucy Fernsby", "tunnel")
        ),
        change(
            "make me a Pickup Day note: each buyer, their puppy's collar, pickup time " +
                "and the balance they owe at pickup",
            Kind.SEVERAL_NOTES,
            listOf("read", "read", "calculate", "write_note", "propose"),
            listOf("Pickup Day", "Tom Delgado", "Carla Benning"),
            listOf("1900", "2050"),
            listOf("Gus Mallory")
        ),
        change(
            "puppy basics fall 2026 is over, put it in an Archive folder",
            Kind.DOCUMENT,
            listOf("create_folder", "move", "propose"),
            listOf("Puppy Basics Fall 2026", "Archive")
        ),
        change(
            "Carla got married, rename her note to Carla Benning-Ortiz",
            Kind.DOCUMENT,
            listOf("rename", "propose"),
            listOf("Carla Benning-Ortiz")
        ),
        change(
            "change Priya's pickup time to 12:00",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("Priya", "12:00")
        ),
        change(
            "tag every client with an unpaid invoice #unpaid",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_tag", "propose"),
            listOf("Walt Hendricks", "Megan Ashby", "Priya Nair"),
            lacks = listOf("Lucy Fernsby", "Megan Pruitt")
        ),
        change(
            "add a task to each puppy buyer's note: send the vaccination record",
            Kind.SEVERAL_NOTES,
            listOf("read", "add_task", "propose"),
            listOf("Tom Delgado", "Priya Nair", "Megan Ashby", "Carla Benning"),
            lacks = listOf("Gus Mallory", "Megan Pruitt")
        ),
        change(
            "check off the vacuum noise thing on the puppy socialization schedule",
            Kind.DOCUMENT,
            listOf("read", "edit_note", "propose"),
            listOf("vacuum")
        )
    )
}
