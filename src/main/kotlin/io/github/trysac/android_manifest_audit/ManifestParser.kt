package io.github.trysac.android_manifest_audit

import org.xml.sax.Attributes
import org.xml.sax.Locator
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import javax.xml.XMLConstants
import javax.xml.parsers.SAXParser
import javax.xml.parsers.SAXParserFactory

private const val MAX_DEPTH = 64
private const val AXML_TYPE: Byte = 3
private const val AXML_HEADER_SIZE: Byte = 8
private const val DISALLOW_DOCTYPE = "http://apache.org/xml/features/disallow-doctype-decl"
private val BINARY_MAGIC = byteArrayOf(AXML_TYPE, 0, AXML_HEADER_SIZE, 0)

/** Reads a text manifest into a [Node] tree without ever resolving a DOCTYPE or an entity. */
internal object ManifestParser {
    fun read(
        path: Path,
        maxBytes: Int,
    ): Node {
        val bytes = load(path, maxBytes)
        if (isBinary(bytes)) throw ManifestError("binary", "binary manifest is not supported")
        val root = parse(bytes)
        if (root.name != "manifest") throw ManifestError("not_manifest", "root element is not manifest")
        return root
    }

    private fun load(
        path: Path,
        maxBytes: Int,
    ): ByteArray {
        try {
            if (Files.size(path) > maxBytes) throw ManifestError("too_large", "manifest is too large")
            return Files.readAllBytes(path)
        } catch (e: IOException) {
            throw ManifestError("io", "cannot read manifest", e)
        }
    }

    private fun isBinary(bytes: ByteArray): Boolean =
        bytes.size >= BINARY_MAGIC.size && BINARY_MAGIC.indices.all { bytes[it] == BINARY_MAGIC[it] }

    private fun parse(bytes: ByteArray): Node {
        val handler = Handler()
        try {
            newParser().parse(ByteArrayInputStream(bytes), handler)
        } catch (e: SAXException) {
            throw malformed(e)
        }
        return handler.root ?: throw ManifestError("malformed", "manifest has no root element")
    }

    private fun newParser(): SAXParser {
        val factory = SAXParserFactory.newInstance()
        factory.isNamespaceAware = true
        factory.setFeature(DISALLOW_DOCTYPE, true)
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        return factory.newSAXParser()
    }

    private fun malformed(e: SAXException): ManifestError =
        if (e.message.orEmpty().contains("DOCTYPE")) {
            ManifestError("doctype", "DOCTYPE is not allowed in a manifest", e)
        } else {
            ManifestError("malformed", "manifest is not well-formed XML", e)
        }

    private class Handler : DefaultHandler() {
        var root: Node? = null
        private val stack = ArrayDeque<Node>()
        private var locator: Locator? = null

        override fun setDocumentLocator(locator: Locator) {
            this.locator = locator
        }

        override fun startElement(
            uri: String,
            localName: String,
            qName: String,
            atts: Attributes,
        ) {
            if (stack.size >= MAX_DEPTH) throw ManifestError("too_deep", "manifest is nested too deeply")
            val node = Node(localName, locator?.lineNumber ?: 0, androidAttrs(atts))
            val parent = stack.lastOrNull()
            if (parent == null) root = node else parent.children.add(node)
            stack.addLast(node)
        }

        override fun endElement(
            uri: String,
            localName: String,
            qName: String,
        ) {
            stack.removeLast()
        }

        private fun androidAttrs(atts: Attributes): Map<String, String> {
            val map = mutableMapOf<String, String>()
            for (i in 0 until atts.length) {
                if (atts.getURI(i) == ANDROID_NS) map[atts.getLocalName(i)] = atts.getValue(i)
            }
            return map
        }
    }
}
