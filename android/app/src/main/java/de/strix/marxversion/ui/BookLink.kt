package de.strix.marxversion.ui

/**
 * 🔗 book links (🦠 #618 "opens at th exact same place"): `https://scagent.de/oh-my-marx/b/?v=<verse id>` = landing page
 *  `bin/book.html` ➡ `ohmymarx://b/<id>` ➡ reader at that ¶
 */
const val BOOK_LINK = "https://scagent.de/oh-my-marx/b/?v="
fun bookLink(verse: String) = BOOK_LINK + verse

/** verse ids: "1,3" · "13,105" · "V1,2" (Vorworte) · "25,34" */
private val BOOK_ID = Regex("[A-Za-z]?[0-9]{1,2},[0-9]{1,4}")
/** th id out o an `ohmymarx://b/<id>` link · th WHOLE path part must be an id (review_1225: "1,1<anything>" matched its front) */
fun bookId(raw: String?): String? = raw?.takeIf { BOOK_ID.matches(it) }
