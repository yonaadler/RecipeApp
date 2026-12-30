// Run about twice a second inside YouTube's own watch page. Each run takes the next step and returns
// what is known so far, or null while the video's details are not there yet.
(function () {
  var response = window.ytInitialPlayerResponse;
  var details = response && response.videoDetails;
  if (!details) return null;

  document.querySelectorAll('video').forEach(function (video) { video.pause(); });

  var tracks = response.captions && response.captions.playerCaptionsTracklistRenderer;
  var hasCaptions = !!(tracks && tracks.captionTracks && tracks.captionTracks.length);

  // The first name is the page's current design, the second its older one.
  var lines = document.querySelectorAll('transcript-segment-view-model, ytd-transcript-segment-renderer');
  var transcript = Array.from(lines).map(function (line) {
    var words = line.querySelector('[role="text"], .segment-text');
    return words ? words.textContent.trim() : '';
  }).join(' ').trim();

  if (hasCaptions && !transcript) {
    var state = window.recipeKeeper = window.recipeKeeper || { nextClick: 0 };
    if (Date.now() >= state.nextClick) {
      // "Show transcript" sits at the end of the description, which has to be opened first.
      var button = document.querySelector('ytd-video-description-transcript-section-renderer button');
      var expand = document.querySelector('ytd-text-inline-expander #expand');
      if (button) {
        button.click();
        state.nextClick = Date.now() + 5000;
      } else if (expand) {
        expand.click();
      }
    }
  }
  return {
    title: details.title || '',
    channel: details.author || '',
    description: details.shortDescription || '',
    hasCaptions: hasCaptions,
    transcript: transcript
  };
})()
