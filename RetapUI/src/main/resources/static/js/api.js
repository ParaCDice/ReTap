window.retapApiUrl = function(path) {
    const localUI =
        ["localhost", "127.0.0.1"].includes(window.location.hostname)
        && window.location.port === "8081";

    if (localUI) {
        return `http://${window.location.hostname}:8080${path}`;
    }

    if (window.location.hostname === "itsamber.gay") {
        return `https://api.itsamber.gay${path}`;
    }

    return path;
};