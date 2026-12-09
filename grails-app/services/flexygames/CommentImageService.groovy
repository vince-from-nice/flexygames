package flexygames

import org.springframework.context.MessageSource
import org.springframework.context.i18n.LocaleContextHolder
import org.springframework.web.multipart.MultipartFile

import java.util.regex.Pattern

/**
 * Stores the images that players upload from the comment editor, and finds them again to show them.
 * Each image gets a random name, so nobody can guess or overwrite another one.
 */
class CommentImageService {

	static final String URL_PREFIX = '/sessions/commentImage/'

	static final Pattern NAME = ~/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\.(gif|png|jpg|webp)/

	static final Map<String, String> CONTENT_TYPES = [gif: 'image/gif', png: 'image/png', jpg: 'image/jpeg', webp: 'image/webp']

	def grailsApplication

	MessageSource messageSource

	/**
	 * Saves the uploaded file and returns the address that shows it.
	 * The type comes from the first bytes of the file, never from its name.
	 */
	String store(MultipartFile file) {
		if (!file || file.empty) throw new IllegalArgumentException(text('fx.error.imageNotSupported'))
		long maxSize = config.maxSize as long
		if (file.size > maxSize) throw new IllegalArgumentException(text('fx.error.imageTooBig', [maxSize.intdiv(1024 * 1024)]))
		byte[] head = new byte[12]
		int read = file.inputStream.withCloseable { it.readNBytes(head, 0, head.length) }
		String extension = extensionOf(read == head.length ? head : Arrays.copyOf(head, read))
		if (!extension) throw new IllegalArgumentException(text('fx.error.imageNotSupported'))
		File directory = new File(config.path as String)
		directory.mkdirs()
		String name = "${UUID.randomUUID()}.${extension}"
		file.transferTo(new File(directory, name))
		URL_PREFIX + name
	}

	/**
	 * The stored image with that name, or null when the name was not given by store().
	 */
	File find(String name) {
		if (!name || !(name ==~ NAME)) return null
		File file = new File(config.path as String, name)
		file.isFile() ? file : null
	}

	static String contentTypeOf(String name) {
		CONTENT_TYPES[name.substring(name.lastIndexOf('.') + 1)]
	}

	static boolean isStoredImageUrl(String url) {
		url?.startsWith(URL_PREFIX) && url.substring(URL_PREFIX.length()) ==~ NAME
	}

	static String extensionOf(byte[] head) {
		String ascii = new String(head, 'ISO-8859-1')
		if (ascii.startsWith('GIF87a') || ascii.startsWith('GIF89a')) return 'gif'
		if (ascii.startsWith('\u0089PNG\r\n\u001a\n')) return 'png'
		if (head.length >= 3 && (head[0] & 0xff) == 0xff && (head[1] & 0xff) == 0xd8 && (head[2] & 0xff) == 0xff) return 'jpg'
		if (ascii.startsWith('RIFF') && ascii.length() >= 12 && ascii.substring(8, 12) == 'WEBP') return 'webp'
		null
	}

	private getConfig() {
		grailsApplication.config.flexygames.fileUpload.commentImage
	}

	private String text(String code, List args = []) {
		messageSource.getMessage(code, args as Object[], LocaleContextHolder.locale)
	}
}
