private String resolveImageUrl(String imageSource) {

    if (imageSource == null || imageSource.trim().isEmpty()) {
        return "";
    }

    imageSource = imageSource.trim();

    if (imageSource.startsWith("https://")
            || imageSource.startsWith("http://")) {
        return imageSource.replace(" ", "%20");
    }

    while (imageSource.startsWith("/")) {
        imageSource = imageSource.substring(1);
    }

    // Preserve paths already supplied by the API.
    if (imageSource.startsWith("uploads/")) {
        return "https://iyaadam.uhd.com.ng/"
                + imageSource.replace(" ", "%20");
    }

    if (imageSource.startsWith("upload/")) {
        return "https://iyaadam.uhd.com.ng/"
                + imageSource.replace(" ", "%20");
    }

    // The existing menu folder.
    return "https://iyaadam.uhd.com.ng/uploads/.%20menu/"
            + imageSource.replace(" ", "%20");
}
