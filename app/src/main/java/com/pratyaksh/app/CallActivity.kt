package com.pratyaksh.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Base64
import android.util.DisplayMetrics
import android.util.Log
import android.view.GestureDetector
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONArray
import org.json.JSONObject
import org.webrtc.*
import java.net.URISyntaxException
import com.pratyaksh.app.AvatarUtils

class CallActivity : AppCompatActivity() {

    private val TAG = "PratyakshCall"
    private val SCREEN_SHARE_CODE = 1001
    private val PERMISSION_CODE = 1002
    private var isPermitted = false

    // region ── Views ──────────────────────────────────────────
    private lateinit var localView: SurfaceViewRenderer
    private lateinit var speakerVideoView: SurfaceViewRenderer
    private lateinit var statusText: TextView
    private lateinit var roomBadge: TextView
    private lateinit var sidePanel: FrameLayout
    private lateinit var chatPanel: LinearLayout
    private lateinit var participantsPanel: LinearLayout
    private lateinit var pollPanel: LinearLayout
    private lateinit var chatScroll: ScrollView
    private lateinit var chatInput: EditText
    private lateinit var participantsList: LinearLayout
    private lateinit var createPollForm: LinearLayout
    private lateinit var activePollView: LinearLayout
    private lateinit var pollOptionsContainer: LinearLayout
    private lateinit var pollQuestionText: TextView
    private lateinit var screenShareLabel: TextView
    private lateinit var handNotif: TextView
    private lateinit var handLabel: TextView
    private lateinit var localAvatar: TextView
    private lateinit var localMuteIcon: ImageView
    private lateinit var chatMessagesContainer: LinearLayout
    private lateinit var localHandIcon: TextView
    private lateinit var speakerAvatar: TextView
    private lateinit var speakerName: TextView
    private lateinit var speakerNameContainer: LinearLayout
    private lateinit var speakerMuteIcon: ImageView
    private lateinit var speakerHandIcon: TextView
    private lateinit var speakerBorder: View
    private lateinit var thumbnailContainer: LinearLayout
    private lateinit var galleryRecyclerView: RecyclerView
    private lateinit var galleryViewContainer: View
    private lateinit var galleryEmptyText: TextView
    private lateinit var galleryBottomBar: View
    private lateinit var speakerViewContainer: View
    private lateinit var thumbnailStrip: View
    // endregion

    // region ── WebRTC ─────────────────────────────────────────
    private lateinit var peerConnectionFactory: PeerConnectionFactory
    private val peerConnections = mutableMapOf<String, PeerConnection>()
    private val remoteVideoViews = mutableMapOf<String, SurfaceViewRenderer>()
    private val remoteAvatars = mutableMapOf<String, TextView>()
    private val remoteVideoTracks = mutableMapOf<String, VideoTrack>()
    private var localVideoTrack: VideoTrack? = null
    private var localAudioTrack: AudioTrack? = null
    private var screenShareTrack: VideoTrack? = null
    private lateinit var eglBase: EglBase

    private val ICE_SERVERS = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:openrelay.metered.ca:80").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80")
            .setUsername("openrelayproject").setPassword("openrelayproject").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443")
            .setUsername("openrelayproject").setPassword("openrelayproject").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:443?transport=tcp")
            .setUsername("openrelayproject").setPassword("openrelayproject").createIceServer(),
        PeerConnection.IceServer.builder("turn:openrelay.metered.ca:80?transport=tcp")
            .setUsername("openrelayproject").setPassword("openrelayproject").createIceServer()
    )
    // endregion

    // region ── State ──────────────────────────────────────────
    private var socket: Socket? = null
    private var roomId = ""
    private var displayName = "Pratyaksh User"
    private var avatarColor = "#FF6B6B"
    private var profileImage: String? = null
    private var micEnabled = true
    private var camEnabled = true
    private var handRaised = false
    private var isSharingScreen = false
    private var sidePanelMode = ""
    private var activePoll: JSONObject? = null
    private var myVoteIndex = -1
    private var myIsHost: Boolean = false
    private var pinnedPeerId: String? = null
    private var isFullscreen = false
    private var isSpeakerView = true
    private var currentSpeakerId: String? = null
    private var activePeerIds = mutableListOf<String>()
    private var participantsMap = mutableMapOf<String, ParticipantInfo>()
    private var remoteMuteState = mutableMapOf<String, Boolean>()
    private var remoteCameraState = mutableMapOf<String, Boolean>()
    private var remoteHandState = mutableMapOf<String, Boolean>()
    private var galleryAdapter: GalleryAdapter? = null
    // endregion

    data class ParticipantInfo(
        val name: String,
        val avatarColor: String,
        val profileImage: String?,
        val isHost: Boolean,
        var isMuted: Boolean = false,
        var cameraEnabled: Boolean = true,
        var isHandRaised: Boolean = false
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_call)

        roomId      = intent.getStringExtra("room_id") ?: "default"
        displayName = intent.getStringExtra("display_name") ?: "Pratyaksh User"
        
        val prefs = getSharedPreferences("PratyakshPrefs", Context.MODE_PRIVATE)
        avatarColor = prefs.getString("avatar_color", "#FF6B6B") ?: "#FF6B6B"
        profileImage = prefs.getString("profile_image", null)
        
        bindViews()

        roomBadge.text = "🔴 $roomId"
        eglBase = EglBase.create()
        localView.init(eglBase.eglBaseContext, null)
        speakerVideoView.init(eglBase.eglBaseContext, null)
        localView.setMirror(true)
        speakerVideoView.setMirror(false)
        
        updateLocalAvatar()
        setupGalleryAdapter()
        setupViewSwitching()
        setupControls()

        checkPermissionsAndStart()
    }

    private fun bindViews() {
        localView           = findViewById(R.id.localVideoView)
        speakerVideoView    = findViewById(R.id.speakerVideoView)
        statusText          = findViewById(R.id.statusText)
        roomBadge           = findViewById(R.id.roomBadge)
        sidePanel           = findViewById(R.id.sidePanel)
        chatPanel           = findViewById(R.id.chatPanel)
        participantsPanel    = findViewById(R.id.participantsPanel)
        pollPanel           = findViewById(R.id.pollPanel)
        chatScroll          = findViewById(R.id.chatScroll)
        chatInput           = findViewById(R.id.chatInput)
        participantsList    = findViewById(R.id.participantsList)
        createPollForm      = findViewById(R.id.createPollForm)
        activePollView      = findViewById(R.id.activePollView)
        pollOptionsContainer= findViewById(R.id.pollOptionsContainer)
        pollQuestionText    = findViewById(R.id.pollQuestionText)
        screenShareLabel    = findViewById(R.id.screenShareLabel)
        handNotif           = findViewById(R.id.handNotif)
        handLabel           = findViewById(R.id.handLabel)
        localAvatar         = findViewById(R.id.localAvatar)
        localMuteIcon       = findViewById(R.id.localMuteIcon)
        chatMessagesContainer = findViewById(R.id.chatMessagesContainer)
        localHandIcon       = findViewById(R.id.localHandIcon)
        speakerAvatar       = findViewById(R.id.speakerAvatar)
        speakerName         = findViewById(R.id.speakerName)
        speakerNameContainer= findViewById(R.id.speakerNameContainer)
        speakerMuteIcon     = findViewById(R.id.speakerMuteIcon)
        speakerHandIcon     = findViewById(R.id.speakerHandIcon)
        speakerBorder       = findViewById(R.id.speakingBorder)
        thumbnailContainer  = findViewById(R.id.thumbnailContainer)
        galleryRecyclerView = findViewById(R.id.galleryRecyclerView)
        galleryViewContainer= findViewById(R.id.galleryViewContainer)
        galleryEmptyText    = findViewById(R.id.galleryEmptyText)
        galleryBottomBar    = findViewById(R.id.galleryBottomBar)
        speakerViewContainer= findViewById(R.id.speakerViewContainer)
        thumbnailStrip      = findViewById(R.id.thumbnailStrip)
        
        findViewById<LinearLayout>(R.id.localNameContainer).visibility = View.VISIBLE
        findViewById<TextView>(R.id.localNameAvatar).apply {
            text = AvatarUtils.initialsFromName(displayName)
            try { background.setTint(Color.parseColor(avatarColor)) } catch (_: Exception) {}
        }
        findViewById<TextView>(R.id.localVideoName).text = displayName
    }

    private fun setupGalleryAdapter() {
        galleryAdapter = GalleryAdapter(this)
        galleryRecyclerView.layoutManager = GridLayoutManager(this, 2)
        galleryRecyclerView.adapter = galleryAdapter
    }

    private fun setupViewSwitching() {
        findViewById<TextView>(R.id.btnGalleryView).setOnClickListener {
            switchToGalleryView()
        }
        
        findViewById<TextView>(R.id.btnSwitchToSpeaker).setOnClickListener {
            switchToSpeakerView()
        }
        
        findViewById<TextView>(R.id.btnSwitchToGallery).setOnClickListener {
            switchToGalleryView()
        }
    }

    private fun switchToSpeakerView() {
        isSpeakerView = true
        galleryViewContainer.visibility = View.GONE
        galleryBottomBar.visibility = View.GONE
        speakerViewContainer.visibility = View.VISIBLE
        thumbnailStrip.visibility = View.VISIBLE
        findViewById<View>(R.id.btnGalleryView).visibility = View.VISIBLE
        
        findViewById<TextView>(R.id.btnSwitchToSpeaker).setBackgroundResource(R.drawable.btn_selected_bg)
        findViewById<TextView>(R.id.btnSwitchToSpeaker).setTextColor(Color.WHITE)
        findViewById<TextView>(R.id.btnSwitchToGallery).setBackgroundResource(R.drawable.btn_unselected_bg)
        findViewById<TextView>(R.id.btnSwitchToGallery).setTextColor(Color.parseColor("#AEAEB2"))
        
        updateSpeakerView()
    }

    private fun switchToGalleryView() {
        isSpeakerView = false
        speakerViewContainer.visibility = View.GONE
        thumbnailStrip.visibility = View.GONE
        galleryViewContainer.visibility = View.VISIBLE
        galleryBottomBar.visibility = View.VISIBLE
        findViewById<View>(R.id.btnGalleryView).visibility = View.GONE
        
        findViewById<TextView>(R.id.btnSwitchToSpeaker).setBackgroundResource(R.drawable.btn_unselected_bg)
        findViewById<TextView>(R.id.btnSwitchToSpeaker).setTextColor(Color.parseColor("#AEAEB2"))
        findViewById<TextView>(R.id.btnSwitchToGallery).setBackgroundResource(R.drawable.btn_selected_bg)
        findViewById<TextView>(R.id.btnSwitchToGallery).setTextColor(Color.WHITE)
        
        galleryAdapter?.updateParticipants(activePeerIds.toList(), participantsMap)
        
        if (activePeerIds.isEmpty()) {
            galleryEmptyText.visibility = View.VISIBLE
        } else {
            galleryEmptyText.visibility = View.GONE
        }
    }

    private fun updateSpeakerView() {
        val allPeerIds = activePeerIds.toList()
        
        if (allPeerIds.isEmpty()) {
            speakerVideoView.visibility = View.GONE
            findViewById<View>(R.id.speakerAvatarContainer).visibility = View.VISIBLE
            speakerNameContainer.visibility = View.GONE
            speakerMuteIcon.visibility = View.GONE
            speakerHandIcon.visibility = View.GONE
            speakerBorder.visibility = View.GONE
            return
        }
        
        val speakerId = currentSpeakerId ?: allPeerIds.first()
        
        speakerVideoView.visibility = View.VISIBLE
        findViewById<View>(R.id.speakerAvatarContainer).visibility = View.GONE
        speakerNameContainer.visibility = View.VISIBLE
        speakerBorder.visibility = if (speakerId == currentSpeakerId) View.VISIBLE else View.GONE
        
        val participant = participantsMap[speakerId]
        if (participant != null) {
            findViewById<TextView>(R.id.speakerNameText).text = participant.name
            
            val speakerNameAvatarImg = findViewById<ImageView>(R.id.speakerNameAvatar)
            val speakerNameAvatarTxt = findViewById<TextView>(R.id.speakerNameAvatarText)
            
            if (participant.profileImage != null) {
                val bitmap = AvatarUtils.bitmapFromBase64(participant.profileImage)
                if (bitmap != null) {
                    speakerNameAvatarImg.visibility = View.VISIBLE
                    speakerNameAvatarTxt.visibility = View.GONE
                    speakerNameAvatarImg.setImageBitmap(bitmap)
                } else {
                    speakerNameAvatarImg.visibility = View.GONE
                    speakerNameAvatarTxt.visibility = View.VISIBLE
                    speakerNameAvatarTxt.text = AvatarUtils.initialsFromName(participant.name)
                    try {
                        speakerNameAvatarTxt.background.setTint(Color.parseColor(participant.avatarColor))
                    } catch (_: Exception) {}
                }
            } else {
                speakerNameAvatarImg.visibility = View.GONE
                speakerNameAvatarTxt.visibility = View.VISIBLE
                    speakerNameAvatarTxt.text = AvatarUtils.initialsFromName(participant.name)
                try {
                    speakerNameAvatarTxt.background.setTint(Color.parseColor(participant.avatarColor))
                } catch (_: Exception) {}
            }
            
            findViewById<TextView>(R.id.speakerHostBadge).visibility = if (participant.isHost) View.VISIBLE else View.GONE
            speakerMuteIcon.visibility = if (participant.isMuted) View.VISIBLE else View.GONE
            speakerHandIcon.visibility = if (participant.isHandRaised) View.VISIBLE else View.GONE
        }
        
        updateThumbnailStrip(allPeerIds.filter { it != speakerId })
    }

    private fun updateThumbnailStrip(otherPeerIds: List<String>) {
        thumbnailContainer.removeAllViews()
        
        otherPeerIds.forEach { peerId ->
            val participant = participantsMap[peerId] ?: return@forEach
            
            val thumbnailView = LayoutInflater.from(this).inflate(R.layout.item_thumbnail, thumbnailContainer, false)
            val videoView = thumbnailView.findViewById<SurfaceViewRenderer>(R.id.thumbnailVideo)
            val avatar = thumbnailView.findViewById<ImageView>(R.id.thumbnailAvatar)
            val avatarText = thumbnailView.findViewById<TextView>(R.id.thumbnailAvatarText)
            val nameText = thumbnailView.findViewById<TextView>(R.id.thumbnailName)
            val muteIcon = thumbnailView.findViewById<ImageView>(R.id.thumbnailMuteIcon)
            
            videoView.init(eglBase.eglBaseContext, null)
            
            if (participant.cameraEnabled && remoteVideoViews.containsKey(peerId)) {
                videoView.visibility = View.VISIBLE
                avatar.visibility = View.GONE
                avatarText.visibility = View.GONE
                try {
                    // remoteVideoViews[peerId]?.addSink(videoView)
                } catch (_: Exception) {}
            } else {
                videoView.visibility = View.GONE
                avatar.visibility = View.VISIBLE
                avatarText.visibility = View.VISIBLE
                
                if (participant.profileImage != null) {
                    val bitmap = AvatarUtils.bitmapFromBase64(participant.profileImage)
                    if (bitmap != null) {
                        avatar.setImageBitmap(bitmap)
                    } else {
                        showAvatarInitials(avatar, avatarText, participant.name, participant.avatarColor)
                    }
                } else {
                    showAvatarInitials(avatar, avatarText, participant.name, participant.avatarColor)
                }
            }
            
            nameText.text = participant.name
            muteIcon.visibility = if (participant.isMuted) View.VISIBLE else View.GONE
            
            thumbnailView.setOnClickListener {
                currentSpeakerId = peerId
                updateSpeakerView()
            }
            
            thumbnailContainer.addView(thumbnailView)
        }
    }
    
    private fun showAvatarInitials(avatar: ImageView, avatarText: TextView, name: String, color: String) {
        avatar.visibility = View.GONE
        avatarText.visibility = View.VISIBLE
        avatarText.text = AvatarUtils.initialsFromName(name)
        try {
            avatarText.background.setTint(Color.parseColor(color))
        } catch (_: Exception) {}
    }
    
    // Moved to AvatarUtils

    private fun checkPermissionsAndStart() {
        val perms = arrayOf(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO)
        val needed = perms.filter { androidx.core.content.ContextCompat.checkSelfPermission(this, it) != android.content.pm.PackageManager.PERMISSION_GRANTED }
        if (needed.isEmpty()) {
            onPermissionsGranted()
        } else {
            androidx.core.app.ActivityCompat.requestPermissions(this, needed.toTypedArray(), PERMISSION_CODE)
        }
    }

    private fun onPermissionsGranted() {
        isPermitted = true
        initWebRTC()
        connectSignaling()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_CODE && grantResults.all { it == android.content.pm.PackageManager.PERMISSION_GRANTED }) {
            onPermissionsGranted()
        } else {
            Toast.makeText(this, "Camera & Mic permissions required.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun initWebRTC() {
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(applicationContext)
                .setEnableInternalTracer(true).createInitializationOptions()
        )
        peerConnectionFactory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglBase.eglBaseContext))
            .createPeerConnectionFactory()
        startLocalCamera()
    }

    private fun startLocalCamera() {
        val enumerator = Camera2Enumerator(this)
        if (enumerator.deviceNames.isEmpty()) {
            Toast.makeText(this, "No camera found.", Toast.LENGTH_SHORT).show()
            return
        }
        val front = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
            ?: enumerator.deviceNames.first()
        val capturer = enumerator.createCapturer(front, null)
        val helper   = SurfaceTextureHelper.create("CapThread", eglBase.eglBaseContext)
        val vSrc     = peerConnectionFactory.createVideoSource(capturer.isScreencast)
        capturer.initialize(helper, applicationContext, vSrc.capturerObserver)
        capturer.startCapture(1280, 720, 30)
        localVideoTrack = peerConnectionFactory.createVideoTrack("v0", vSrc)
        localVideoTrack?.addSink(localView)
        val aSrc = peerConnectionFactory.createAudioSource(MediaConstraints())
        localAudioTrack = peerConnectionFactory.createAudioTrack("a0", aSrc)

        val prefs = getSharedPreferences("PratyakshPrefs", Context.MODE_PRIVATE)
        if (prefs.getBoolean("mute_mic", false)) {
            micEnabled = false
            localAudioTrack?.setEnabled(false)
        }
        if (prefs.getBoolean("mute_cam", false)) {
            camEnabled = false
            localVideoTrack?.setEnabled(false)
        }
    }

    private fun connectSignaling() {
        if (!isPermitted) return
        val baseUrl = Constants.API_SERVER_URL
        try { socket = IO.socket(baseUrl) }
        catch (e: URISyntaxException) { Log.e(TAG, "Bad URI"); return }

        socket?.on(Socket.EVENT_CONNECT) {
            socket?.emit("join-room", JSONObject().apply {
                put("roomId",      roomId)
                put("userId",      Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID))
                put("displayName", displayName)
                put("avatarColor", avatarColor)
                put("profileImage", profileImage ?: "")
            })
        }

        socket?.on("existing-peers") { args ->
            val arr = args[0] as JSONArray
            runOnUiThread {
                statusText.text = if (arr.length() == 0) "Waiting for others..." else "Connecting..."
            }
            for (i in 0 until arr.length()) {
                val peerId = arr.getString(i)
                activePeerIds.add(peerId)
                createOffer(peerId)
            }
            runOnUiThread { updateUIForAllParticipants() }
        }

        socket?.on("host-status") { args ->
            val isHost = args[0] as Boolean
            myIsHost = isHost
            runOnUiThread {
                findViewById<Button>(R.id.btnHostControls).visibility = if (isHost) View.VISIBLE else View.GONE
                findViewById<Button>(R.id.btnMuteAll).visibility = if (isHost) View.VISIBLE else View.GONE
            }
        }

        socket?.on("new-peer") { args ->
            val data = args[0] as JSONObject
            val peerId = data.getString("peerId")
            val name = data.optString("name", "User")
            val color = data.optString("avatarColor", "#FF6B6B")
            val profileImg = data.optString("profileImage", null)
            Log.d(TAG, "New peer: $peerId — waiting for their offer")
            activePeerIds.add(peerId)
            participantsMap[peerId] = ParticipantInfo(name, color, if (profileImg.isNullOrEmpty()) null else profileImg, false)
            // No createOffer here — let the new peer initiate to avoid glare
            runOnUiThread { updateUIForAllParticipants() }
        }

        socket?.on("relay") { args ->
            val d  = args[0] as JSONObject
            val from = d.getString("fromId")
            val ev   = d.getString("event")
            val payload = d.getJSONObject("data")
            when (ev) {
                "offer"          -> handleOffer(from, payload)
                "answer"         -> handleAnswer(from, payload)
                "ice-candidate"  -> handleIce(from, payload)
                "force-mute-me"  -> handleForceMute()
            }
        }

        socket?.on("peer-left") { args ->
            val d = args[0] as JSONObject
            val peerId = d.getString("peerId")
            peerConnections[peerId]?.dispose()
            peerConnections.remove(peerId)
            remoteVideoViews[peerId]?.release()
            remoteVideoViews.remove(peerId)
            remoteAvatars.remove(peerId)
            activePeerIds.remove(peerId)
            participantsMap.remove(peerId)
            
            if (currentSpeakerId == peerId) {
                currentSpeakerId = activePeerIds.firstOrNull()
            }
            
            runOnUiThread { updateUIForAllParticipants() }
        }

        socket?.on("chat-message") { args ->
            val msg  = args[0] as JSONObject
            val name = msg.getString("name")
            val text = msg.getString("message")
            val time = msg.getString("time")
            runOnUiThread { appendChatMessage(name, text, time, msg.getString("fromId") == socket?.id()) }
        }

        socket?.on("participants-update") { args ->
            val arr = args[0] as JSONArray
            val newParticipants = mutableMapOf<String, ParticipantInfo>()
            for (i in 0 until arr.length()) {
                val p = arr.getJSONObject(i)
                val socketId = p.getString("socketId")
                val name = p.getString("name")
                val color = p.optString("avatarColor", "#FF6B6B")
                val profileImg = p.optString("profileImage", null)
                val isHost = p.optBoolean("isHost", false)
                val isHandRaised = p.optBoolean("handRaised", false)
                
                val existing = participantsMap[socketId]
                newParticipants[socketId] = ParticipantInfo(
                    name, color, 
                    if (profileImg.isNullOrEmpty()) existing?.profileImage else profileImg,
                    isHost,
                    existing?.isMuted ?: false,
                    existing?.cameraEnabled ?: true,
                    isHandRaised
                )
            }
            participantsMap.clear()
            participantsMap.putAll(newParticipants)
            runOnUiThread { updateUIForAllParticipants() }
        }

        socket?.on("hand-raised") { args ->
            val d    = args[0] as JSONObject
            val peerId = d.optString("peerId")
            val name = d.getString("name")
            
            participantsMap[peerId]?.isHandRaised = true
            
            if (remoteHandState[peerId] != true) {
                remoteHandState[peerId] = true
                runOnUiThread {
                    handNotif.text = "✋ $name raised their hand"
                    handNotif.visibility = View.VISIBLE
                    handNotif.postDelayed({ handNotif.visibility = View.GONE }, 4000)
                }
            }
        }

        socket?.on("hand-lowered") { args ->
            val d = args[0] as JSONObject
            val peerId = d.optString("peerId")
            participantsMap[peerId]?.isHandRaised = false
            remoteHandState[peerId] = false
        }

        socket?.on("poll-update") { args ->
            val poll = args[0] as JSONObject
            activePoll = poll
            runOnUiThread { renderActivePoll(poll) }
        }
        
        socket?.on("poll-ended") {
            activePoll = null
            myVoteIndex = -1
            runOnUiThread {
                activePollView.visibility  = View.GONE
                createPollForm.visibility  = View.VISIBLE
                pollOptionsContainer.removeAllViews()
            }
        }

        socket?.on("peer-screen-share") { args ->
            val d      = args[0] as JSONObject
            val active = d.getBoolean("active")
            runOnUiThread {
                screenShareLabel.visibility = if (active) View.VISIBLE else View.GONE
            }
        }

        socket?.on("peer-camera-toggle") { args ->
            val d       = args[0] as JSONObject
            val enabled = d.getBoolean("enabled")
            val pName   = d.optString("name", "User")
            val pColor  = d.optString("avatarColor", "#FF6B6B")
            val fromId  = d.optString("fromId")
            
            participantsMap[fromId]?.cameraEnabled = enabled
            remoteCameraState[fromId] = enabled
            
            runOnUiThread {
                if (currentSpeakerId == fromId) {
                    if (enabled) {
                        speakerVideoView.visibility = View.VISIBLE
                        findViewById<View>(R.id.speakerAvatarContainer).visibility = View.GONE
                    } else {
                        speakerVideoView.visibility = View.GONE
                        findViewById<View>(R.id.speakerAvatarContainer).visibility = View.VISIBLE
                        speakerAvatar.text = AvatarUtils.initialsFromName(pName)
                        try { speakerAvatar.background.setTint(Color.parseColor(pColor)) } catch (_: Exception) {}
                    }
                }
            }
        }

        socket?.on("peer-mic-toggle") { args ->
            val d       = args[0] as JSONObject
            val enabled = d.getBoolean("enabled")
            val fromId  = d.optString("fromId")
            
            participantsMap[fromId]?.isMuted = !enabled
            remoteMuteState[fromId] = !enabled
            
            runOnUiThread {
                if (currentSpeakerId == fromId) {
                    speakerMuteIcon.visibility = if (!enabled) View.VISIBLE else View.GONE
                }
            }
        }

        socket?.on("get-kicked") {
            runOnUiThread {
                Toast.makeText(this, "Removed from session by Host.", Toast.LENGTH_LONG).show()
                finish()
            }
        }

        socket?.on("force-mute") {
            handleForceMute()
        }
        
        socket?.on("force-pin-video") { args ->
            val d = args[0] as JSONObject
            val targetId = d.getString("targetId")
            pinnedPeerId = targetId
            currentSpeakerId = targetId
            runOnUiThread {
                findViewById<TextView>(R.id.pinLabel).apply {
                    text = "📌 ${participantsMap[targetId]?.name ?: "Participant"}"
                    visibility = View.VISIBLE
                }
                if (isSpeakerView) updateSpeakerView()
            }
        }
        
        socket?.on("force-unpin-video") {
            pinnedPeerId = null
            runOnUiThread {
                findViewById<TextView>(R.id.pinLabel).visibility = View.GONE
            }
        }

        socket?.connect()
    }

    private fun handleForceMute() {
        runOnUiThread {
            micEnabled = false
            localAudioTrack?.setEnabled(false)
            localMuteIcon.visibility = View.VISIBLE
            findViewById<ImageButton>(R.id.btnMic).alpha = 0.5f
            Toast.makeText(this, "Host muted everyone.", Toast.LENGTH_LONG).show()
            
            socket?.emit("relay-broadcast", JSONObject().apply {
                put("roomId", roomId); put("event", "peer-mic-toggle")
                put("data", JSONObject().apply {
                    put("enabled", false)
                    put("fromId", socket?.id())
                })
            })
        }
    }

    private fun updateUIForAllParticipants() {
        if (isSpeakerView) {
            updateSpeakerView()
        } else {
            galleryAdapter?.updateParticipants(activePeerIds.toList(), participantsMap)
            galleryEmptyText.visibility = if (activePeerIds.isEmpty()) View.VISIBLE else View.GONE
        }
        
        statusText.visibility = if (activePeerIds.isEmpty()) View.VISIBLE else View.GONE
        if (activePeerIds.isEmpty()) {
            statusText.text = "Waiting for others to join..."
        }
    }

    private fun updateLocalAvatar() {
        val localAvatarImg = findViewById<ImageView>(R.id.localAvatarImg)
        val localAvatarInitials = findViewById<TextView>(R.id.localAvatar)
        
        if (profileImage != null) {
            val bitmap = AvatarUtils.bitmapFromBase64(profileImage!!)
            if (bitmap != null) {
                localAvatarImg.visibility = View.VISIBLE
                localAvatarInitials.visibility = View.GONE
                localAvatarImg.setImageBitmap(bitmap)
            } else {
                localAvatarImg.visibility = View.GONE
                localAvatarInitials.visibility = View.VISIBLE
                localAvatarInitials.text = AvatarUtils.initialsFromName(displayName)
                try { localAvatarInitials.background.setTint(Color.parseColor(avatarColor)) } catch (_: Exception) {}
            }
        } else {
            localAvatarImg.visibility = View.GONE
            localAvatarInitials.visibility = View.VISIBLE
            localAvatarInitials.text = AvatarUtils.initialsFromName(displayName)
            try { localAvatarInitials.background.setTint(Color.parseColor(avatarColor)) } catch (_: Exception) {}
        }
        
        val localNameAvatarImg = findViewById<ImageView>(R.id.localNameAvatarImg)
        val localNameAvatarTxt = findViewById<TextView>(R.id.localNameAvatar)
        
        if (profileImage != null) {
            val bitmap = AvatarUtils.bitmapFromBase64(profileImage!!)
            if (bitmap != null) {
                localNameAvatarImg.visibility = View.VISIBLE
                localNameAvatarTxt.visibility = View.GONE
                localNameAvatarImg.setImageBitmap(bitmap)
            } else {
                localNameAvatarImg.visibility = View.GONE
                localNameAvatarTxt.visibility = View.VISIBLE
                localNameAvatarTxt.text = AvatarUtils.initialsFromName(displayName)
                try { localNameAvatarTxt.background.setTint(Color.parseColor(avatarColor)) } catch (_: Exception) {}
            }
        } else {
            localNameAvatarImg.visibility = View.GONE
            localNameAvatarTxt.visibility = View.VISIBLE
            localNameAvatarTxt.text = AvatarUtils.initialsFromName(displayName)
            try { localNameAvatarTxt.background.setTint(Color.parseColor(avatarColor)) } catch (_: Exception) {}
        }
    }

    private fun buildPC(targetId: String): PeerConnection? {
        if (remoteVideoViews.containsKey(targetId)) {
            return peerConnections[targetId]
        }
        
        val videoView = SurfaceViewRenderer(this)
        videoView.init(eglBase.eglBaseContext, null)
        videoView.setMirror(false)
        remoteVideoViews[targetId] = videoView
        
        val cfg = PeerConnection.RTCConfiguration(ICE_SERVERS)
        return peerConnectionFactory.createPeerConnection(cfg, object : PeerConnection.Observer {
            override fun onIceCandidate(c: IceCandidate) {
                relay(targetId, "ice-candidate", JSONObject().apply {
                    put("sdpMid", c.sdpMid); put("sdpMLineIndex", c.sdpMLineIndex); put("sdp", c.sdp)
                })
            }
            
            override fun onAddStream(stream: MediaStream) {
                runOnUiThread {
                    val videoTrack = stream.videoTracks.firstOrNull()
                    if (videoTrack != null) {
                        remoteVideoTracks[targetId] = videoTrack
                        try { videoTrack.removeSink(speakerVideoView) } catch (_: Exception) {}
                        videoTrack.addSink(speakerVideoView)
                        speakerVideoView.visibility = View.VISIBLE
                        findViewById<View>(R.id.speakerAvatarContainer).visibility = View.GONE
                    }
                    currentSpeakerId = targetId
                    updateUIForAllParticipants()
                }
            }
            
            override fun onSignalingChange(p0: PeerConnection.SignalingState?)  {}
            
            override fun onIceConnectionChange(s: PeerConnection.IceConnectionState?) {
                if (s == PeerConnection.IceConnectionState.CONNECTED || s == PeerConnection.IceConnectionState.COMPLETED) {
                    runOnUiThread { statusText.visibility = View.GONE }
                } else if (s == PeerConnection.IceConnectionState.DISCONNECTED || s == PeerConnection.IceConnectionState.FAILED) {
                    runOnUiThread { statusText.text = "Connection lost..." }
                }
            }
            
            override fun onIceConnectionReceivingChange(p0: Boolean)  {}
            override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
            override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
            override fun onRemoveStream(p0: MediaStream?) {}
            override fun onDataChannel(p0: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
            
            override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is VideoTrack) {
                    remoteVideoTracks[targetId] = track
                    runOnUiThread {
                        try { track.removeSink(speakerVideoView) } catch (_: Exception) {}
                        track.addSink(speakerVideoView)
                        speakerVideoView.visibility = View.VISIBLE
                        findViewById<View>(R.id.speakerAvatarContainer).visibility = View.GONE
                        currentSpeakerId = targetId
                        updateUIForAllParticipants()
                    }
                }
            }
        })
    }

    private fun addLocalTracks(pc: PeerConnection, peerId: String) {
        val streamId = "local-$peerId"
        val stream = peerConnectionFactory.createLocalMediaStream(streamId)
        localVideoTrack?.let { stream.addTrack(it) }
        localAudioTrack?.let { stream.addTrack(it) }
        pc.addStream(stream)
    }

    private fun createOffer(targetId: String) {
        val pc = buildPC(targetId) ?: return
        peerConnections[targetId] = pc
        addLocalTracks(pc, targetId)
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                if (sdp == null) return
                pc.setLocalDescription(SimpleSdpObserver(), sdp)
                relay(targetId, "offer", JSONObject().apply {
                    put("type", sdp.type.canonicalForm()); put("sdp", sdp.description)
                })
            }
        }, MediaConstraints())
    }

    private fun handleOffer(fromId: String, payload: JSONObject) {
        val pc = buildPC(fromId) ?: return
        peerConnections[fromId] = pc
        addLocalTracks(pc, fromId)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(sdp: SessionDescription?) {
                        if (sdp == null) return
                        pc.setLocalDescription(SimpleSdpObserver(), sdp)
                        relay(fromId, "answer", JSONObject().apply {
                            put("type", sdp.type.canonicalForm()); put("sdp", sdp.description)
                        })
                    }
                }, MediaConstraints())
            }
        }, SessionDescription(
            SessionDescription.Type.fromCanonicalForm(payload.getString("type")), payload.getString("sdp")
        ))
    }

    private fun handleAnswer(fromId: String, payload: JSONObject) {
        peerConnections[fromId]?.setRemoteDescription(SimpleSdpObserver(), SessionDescription(
            SessionDescription.Type.fromCanonicalForm(payload.getString("type")), payload.getString("sdp")
        ))
    }

    private fun handleIce(fromId: String, payload: JSONObject) {
        peerConnections[fromId]?.addIceCandidate(IceCandidate(
            payload.getString("sdpMid"), payload.getInt("sdpMLineIndex"), payload.getString("sdp")
        ))
    }

    private fun relay(targetId: String, event: String, data: JSONObject) {
        socket?.emit("relay", JSONObject().apply {
            put("targetId", targetId); put("event", event); put("data", data)
        })
    }

    private fun setupControls() {
        val btnMic = findViewById<ImageButton>(R.id.btnMic)
        val btnCam = findViewById<ImageButton>(R.id.btnCam)

        fun updateMicUI() {
            btnMic.setImageResource(if (micEnabled) R.drawable.ic_mic_on else R.drawable.ic_mic_off)
            btnMic.alpha = if (micEnabled) 1f else 0.6f
            localMuteIcon.visibility = if (micEnabled) View.GONE else View.VISIBLE
        }
        
        fun updateCamUI() {
            btnCam.setImageResource(if (camEnabled) R.drawable.ic_videocam_on else R.drawable.ic_videocam_off)
            btnCam.alpha = if (camEnabled) 1f else 0.6f
            localView.visibility = if (camEnabled) View.VISIBLE else View.INVISIBLE
            localAvatar.visibility = if (camEnabled) View.GONE else View.VISIBLE
            if (!camEnabled) localAvatar.text = AvatarUtils.initialsFromName(displayName)
        }

        updateMicUI()
        updateCamUI()

        btnMic.setOnClickListener {
            micEnabled = !micEnabled
            localAudioTrack?.setEnabled(micEnabled)
            updateMicUI()
            Toast.makeText(this, if (micEnabled) "Mic ON" else "Muted", Toast.LENGTH_SHORT).show()
            socket?.emit("relay-broadcast", JSONObject().apply {
                put("roomId", roomId); put("event", "peer-mic-toggle")
                put("data", JSONObject().apply {
                    put("enabled", micEnabled)
                    put("fromId", socket?.id())
                })
            })
        }

        btnCam.setOnClickListener {
            camEnabled = !camEnabled
            localVideoTrack?.setEnabled(camEnabled)
            updateCamUI()
            socket?.emit("relay-broadcast", JSONObject().apply {
                put("roomId", roomId); put("event", "peer-camera-toggle")
                put("data", JSONObject().apply {
                    put("enabled", camEnabled)
                    put("name", displayName)
                    put("avatarColor", avatarColor)
                    put("fromId", socket?.id())
                })
            })
        }

        findViewById<ImageButton>(R.id.btnEndCall).setOnClickListener { finish() }

        findViewById<ImageButton>(R.id.btnScreenShare).setOnClickListener {
            if (!isSharingScreen) requestScreenShare() else stopScreenShare()
        }

        findViewById<ImageButton>(R.id.btnChat).setOnClickListener { togglePanel("chat") }
        findViewById<ImageButton>(R.id.btnParticipants).setOnClickListener { togglePanel("participants") }

        findViewById<ImageButton>(R.id.btnRaiseHand).setOnClickListener {
            handRaised = !handRaised
            val ev = if (handRaised) "raise-hand" else "lower-hand"
            socket?.emit(ev, JSONObject().put("roomId", roomId))
            localHandIcon.visibility = if (handRaised) View.VISIBLE else View.GONE
            handLabel.text = if (handRaised) "✋ Hand" else "Hand"
            handLabel.setTextColor(if (handRaised) Color.parseColor("#FF9F0A") else Color.parseColor("#AEAEB2"))
        }

        findViewById<ImageButton>(R.id.btnPoll).setOnClickListener { togglePanel("poll") }

        findViewById<Button>(R.id.chatSendBtn).setOnClickListener { sendChat() }
        findViewById<Button>(R.id.launchPollBtn).setOnClickListener { launchPoll() }

        findViewById<Button>(R.id.endPollBtn).setOnClickListener {
            socket?.emit("end-poll", JSONObject().put("roomId", roomId))
        }

        findViewById<Button>(R.id.btnMuteAll).setOnClickListener {
            socket?.emit("host-action-mute-all", JSONObject().apply { put("roomId", roomId) })
            Toast.makeText(this, "Muted all", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnHostControls).setOnClickListener {
            val options = arrayOf("Mute All", "End Meeting")
            AlertDialog.Builder(this)
                .setTitle("Host Controls")
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> socket?.emit("host-action-mute-all", JSONObject().apply { put("roomId", roomId) })
                        1 -> {
                            socket?.emit("relay-broadcast", JSONObject().apply {
                                put("roomId", roomId); put("event", "get-kicked"); put("data", JSONObject())
                            })
                            finish()
                        }
                    }
                }
                .show()
        }
    }

    private fun togglePanel(mode: String) {
        if (sidePanelMode == mode && sidePanel.visibility == View.VISIBLE) {
            sidePanel.visibility = View.GONE
            sidePanelMode = ""
            return
        }
        sidePanelMode = mode
        sidePanel.visibility = View.VISIBLE
        chatPanel.visibility = if (mode == "chat") View.VISIBLE else View.GONE
        participantsPanel.visibility = if (mode == "participants") View.VISIBLE else View.GONE
        pollPanel.visibility = if (mode == "poll") View.VISIBLE else View.GONE
        
        if (mode == "participants") {
            renderParticipantsList()
        }
    }

    private fun sendChat() {
        val msg = chatInput.text.toString().trim()
        if (msg.isEmpty()) return
        socket?.emit("chat-message", JSONObject().apply {
            put("roomId", roomId); put("message", msg)
        })
        chatInput.setText("")
    }

    private fun appendChatMessage(name: String, msg: String, time: String, isMine: Boolean) {
        val tv = TextView(this).apply {
            text = if (isMine) "You  $time\n$msg" else "$name  $time\n$msg"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(10, 8, 10, 8)
            setBackgroundColor(if (isMine) 0x33FF9933.toInt() else 0x1Affffff.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 4, 0, 4) }
        }
        chatMessagesContainer.addView(tv)
        chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun renderParticipantsList() {
        participantsList.removeAllViews()
        participantsMap.forEach { (peerId, participant) ->
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(8, 10, 8, 10)
                gravity = android.view.Gravity.CENTER_VERTICAL
            }

            val avatar = TextView(this).apply {
                text = AvatarUtils.initialsFromName(participant.name)
                textSize = 16f
                setTextColor(Color.WHITE)
                gravity = android.view.Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(40, 40).apply { setMargins(0, 0, 12, 0) }
                try { background.setTint(Color.parseColor(participant.avatarColor)) } catch (_: Exception) {}
            }

            val tv = TextView(this).apply {
                text = "${if (participant.isHost) "👑 " else ""}${if (participant.isHandRaised) "✋ " else ""}${participant.name}"
                textSize = 14f
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            container.addView(avatar)
            container.addView(tv)

            if (myIsHost && peerId != socket?.id()) {
                val btnOpts = ImageButton(this).apply {
                    setImageResource(android.R.drawable.ic_menu_more)
                    setBackgroundResource(0)
                    setOnClickListener {
                        val options = arrayOf("Mute", "Pin Video", "Remove")
                        AlertDialog.Builder(this@CallActivity)
                            .setTitle("Host: ${participant.name}")
                            .setItems(options) { _, which ->
                                when (which) {
                                    0 -> relay(peerId, "force-mute-me", JSONObject())
                                    1 -> socket?.emit("host-action-pin-target", JSONObject().apply {
                                        put("roomId", roomId); put("targetId", peerId)
                                    })
                                    2 -> socket?.emit("kick-peer", JSONObject().apply {
                                        put("roomId", roomId); put("targetId", peerId)
                                    })
                                }
                            }
                            .show()
                    }
                }
                container.addView(btnOpts)
            }

            participantsList.addView(container)
        }
    }

    private fun launchPoll() {
        val q  = findViewById<EditText>(R.id.pollQuestion).text.toString().trim()
        val o1 = findViewById<EditText>(R.id.pollOption1).text.toString().trim()
        val o2 = findViewById<EditText>(R.id.pollOption2).text.toString().trim()
        val o3 = findViewById<EditText>(R.id.pollOption3).text.toString().trim()
        if (q.isEmpty() || o1.isEmpty() || o2.isEmpty()) {
            Toast.makeText(this, "Enter question and 2 options", Toast.LENGTH_SHORT).show()
            return
        }
        val options = JSONArray().apply { put(o1); put(o2); if (o3.isNotEmpty()) put(o3) }
        socket?.emit("create-poll", JSONObject().apply {
            put("roomId", roomId); put("question", q); put("options", options)
        })
    }

    private fun renderActivePoll(poll: JSONObject) {
        createPollForm.visibility = View.GONE
        activePollView.visibility = View.VISIBLE
        pollQuestionText.text = poll.getString("question")
        pollOptionsContainer.removeAllViews()

        val options = poll.getJSONArray("options")
        val totalVotes = (0 until options.length()).sumOf { options.getJSONObject(it).getInt("votes") }

        for (i in 0 until options.length()) {
            val opt = options.getJSONObject(i)
            val votes = opt.getInt("votes")
            val pct = if (totalVotes > 0) (votes * 100 / totalVotes) else 0

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, 0, 0, 12) }
            }

            val btn = Button(this).apply {
                text = "${opt.getString("text")}   ($votes votes • $pct%)"
                textSize = 13f
                setTextColor(Color.WHITE)
                backgroundTintList = android.content.res.ColorStateList.valueOf(
                    if (myVoteIndex == i) 0xFF138808.toInt() else 0x33FFFFFF.toInt()
                )
                val capturedIndex = i
                setOnClickListener {
                    myVoteIndex = capturedIndex
                    socket?.emit("vote-poll", JSONObject().apply {
                        put("roomId", roomId); put("optionIndex", capturedIndex)
                    })
                }
            }

            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = pct
                progressTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#FF9933"))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 8
                ).apply { setMargins(0, 4, 0, 0) }
            }

            row.addView(btn)
            row.addView(bar)
            pollOptionsContainer.addView(row)
        }
    }

    private fun requestScreenShare() {
        val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        startActivityForResult(mgr.createScreenCaptureIntent(), SCREEN_SHARE_CODE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SCREEN_SHARE_CODE && resultCode == Activity.RESULT_OK && data != null) {
            isSharingScreen = true
            screenShareLabel.visibility = View.VISIBLE
            socket?.emit("screen-share-started", JSONObject().put("roomId", roomId))

            val serviceIntent = Intent(this, MediaProjectionService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }

            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val proj = mgr.getMediaProjection(resultCode, data)

            val vSrc = peerConnectionFactory.createVideoSource(true)
            val helper = SurfaceTextureHelper.create("ScreenThread", eglBase.eglBaseContext)
            val capturer = ScreenCapturerAndroid(data, object : android.media.projection.MediaProjection.Callback() {
                override fun onStop() { this@CallActivity.stopScreenShare() }
            })
            capturer.initialize(helper, applicationContext, vSrc.capturerObserver)
            capturer.startCapture(1280, 720, 15)

            screenShareTrack = peerConnectionFactory.createVideoTrack("screen_v", vSrc)
            peerConnections.values.forEach { pc ->
                pc.senders.firstOrNull { it.track()?.kind() == "video" }?.setTrack(screenShareTrack, false)
            }

            Toast.makeText(this, "Screen sharing started", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopScreenShare() {
        isSharingScreen = false
        screenShareLabel.visibility = View.GONE
        socket?.emit("screen-share-stopped", JSONObject().put("roomId", roomId))
        stopService(Intent(this, MediaProjectionService::class.java))
        peerConnections.values.forEach { pc ->
            pc.senders.firstOrNull { it.track()?.kind() == "video" }?.setTrack(localVideoTrack, false)
        }
        Toast.makeText(this, "Screen sharing stopped", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        peerConnections.values.forEach { it.dispose() }
        localVideoTrack?.dispose()
        localAudioTrack?.dispose()
        localView.release()
        speakerVideoView.release()
        remoteVideoViews.values.forEach { it.release() }
        eglBase.release()
        socket?.disconnect()
    }
}

// Gallery Adapter for RecyclerView
class GalleryAdapter(private val activity: CallActivity) : RecyclerView.Adapter<GalleryAdapter.ViewHolder>() {
    
    private var peerIds: List<String> = emptyList()
    private var participants: Map<String, CallActivity.ParticipantInfo> = emptyMap()
    
    fun updateParticipants(ids: List<String>, map: Map<String, CallActivity.ParticipantInfo>) {
        peerIds = ids
        participants = map
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_gallery_video, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val peerId = peerIds[position]
        val participant = participants[peerId]
        
        if (participant != null) {
            holder.bind(peerId, participant, activity)
        }
    }

    override fun getItemCount() = peerIds.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val videoView: SurfaceViewRenderer = itemView.findViewById(R.id.galleryVideoView)
        private val avatarImg: ImageView = itemView.findViewById(R.id.galleryAvatar)
        private val avatarTxt: TextView = itemView.findViewById(R.id.galleryAvatarText)
        private val nameText: TextView = itemView.findViewById(R.id.galleryNameText)
        private val nameAvatarImg: ImageView = itemView.findViewById(R.id.galleryNameAvatarImg)
        private val nameAvatar: TextView = itemView.findViewById(R.id.galleryNameAvatar)
        private val muteIcon: ImageView = itemView.findViewById(R.id.galleryMuteIcon)
        private val handIcon: TextView = itemView.findViewById(R.id.galleryHandIcon)
        private val hostBadge: TextView = itemView.findViewById(R.id.galleryHostBadge)
        private val speakingBorder: View = itemView.findViewById(R.id.gallerySpeakingBorder)

        fun bind(peerId: String, participant: CallActivity.ParticipantInfo, activity: CallActivity) {
            nameText.text = participant.name
            
            // Name avatar (profile image or initials)
            if (participant.profileImage != null) {
                val bitmap = AvatarUtils.bitmapFromBase64(participant.profileImage)
                if (bitmap != null) {
                    nameAvatarImg.visibility = View.VISIBLE
                    nameAvatar.visibility = View.GONE
                    nameAvatarImg.setImageBitmap(bitmap)
                } else {
                    nameAvatarImg.visibility = View.GONE
                    nameAvatar.visibility = View.VISIBLE
                    nameAvatar.text = AvatarUtils.initialsFromName(participant.name)
                    try {
                        nameAvatar.background.setTint(android.graphics.Color.parseColor(participant.avatarColor))
                    } catch (_: Exception) {}
                }
            } else {
                nameAvatarImg.visibility = View.GONE
                nameAvatar.visibility = View.VISIBLE
                nameAvatar.text = AvatarUtils.initialsFromName(participant.name)
                try {
                    nameAvatar.background.setTint(android.graphics.Color.parseColor(participant.avatarColor))
                } catch (_: Exception) {}
            }
            
            hostBadge.visibility = if (participant.isHost) View.VISIBLE else View.GONE
            muteIcon.visibility = if (participant.isMuted) View.VISIBLE else View.GONE
            handIcon.visibility = if (participant.isHandRaised) View.VISIBLE else View.GONE
            
            val videoViewsField = activity.javaClass.getDeclaredField("remoteVideoViews")
            videoViewsField.isAccessible = true
            @Suppress("UNCHECKED_CAST")
            val views = videoViewsField.get(activity) as? Map<String, SurfaceViewRenderer>
            
            val videoTracksField = activity.javaClass.getDeclaredField("remoteVideoTracks")
            videoTracksField.isAccessible = true
            @Suppress("UNCHECKED_CAST")
            val tracks = videoTracksField.get(activity) as? Map<String, VideoTrack>
            
            if (participant.cameraEnabled && views?.containsKey(peerId) == true) {
                videoView.visibility = View.VISIBLE
                avatarImg.visibility = View.GONE
                avatarTxt.visibility = View.GONE
                try {
                    tracks?.get(peerId)?.let { track ->
                        track.removeSink(videoView)
                        track.addSink(videoView)
                    }
                } catch (_: Exception) {}
            } else {
                videoView.visibility = View.GONE
                
                if (participant.profileImage != null) {
                    val bitmap = AvatarUtils.bitmapFromBase64(participant.profileImage)
                    if (bitmap != null) {
                        avatarImg.visibility = View.VISIBLE
                        avatarTxt.visibility = View.GONE
                        avatarImg.setImageBitmap(bitmap)
                    } else {
                        avatarImg.visibility = View.GONE
                        avatarTxt.visibility = View.VISIBLE
                        avatarTxt.text = AvatarUtils.initialsFromName(participant.name)
                        try {
                            avatarTxt.background.setTint(android.graphics.Color.parseColor(participant.avatarColor))
                        } catch (_: Exception) {}
                    }
                } else {
                    avatarImg.visibility = View.GONE
                    avatarTxt.visibility = View.VISIBLE
                    avatarTxt.text = AvatarUtils.initialsFromName(participant.name)
                    try {
                        avatarTxt.background.setTint(android.graphics.Color.parseColor(participant.avatarColor))
                    } catch (_: Exception) {}
                }
            }
        }
    }
}

// Helper class for WebRTC Signaling
open class SimpleSdpObserver : org.webrtc.SdpObserver {
    override fun onCreateSuccess(p0: org.webrtc.SessionDescription?) {}
    override fun onSetSuccess() {}
    override fun onCreateFailure(p0: String?) {}
    override fun onSetFailure(p0: String?) {}
}
