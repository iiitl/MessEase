package com.theayushyadav11.MessEase.ui.splash.ViewModels

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.navigation.fragment.findNavController
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.firestore
import com.theayushyadav11.MessEase.MainActivity
import com.theayushyadav11.MessEase.R
import com.theayushyadav11.MessEase.utils.Constants.Companion.USERS

class LoginViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val databaeReference = FirebaseDatabase.getInstance().reference
    private val firestoreReference = Firebase.firestore


    /**
     * Says whether the signed-in user already has a profile. A failed read goes to [onFailure],
     * never to `onSuccess(false)`: that would send an existing user to the details screen, which
     * overwrites their profile, designation and notification token included.
     */
    fun isPresent(onFailure: (Exception?) -> Unit, onSuccess: (Boolean) -> Unit) {
        firestoreReference.collection(USERS).document(auth.currentUser?.uid.toString()).get()
            .addOnCompleteListener {
                if (it.isSuccessful) {
                    onSuccess(it.result?.exists() == true)
                } else {
                    onFailure(it.exception)
                }
            }
    }
}