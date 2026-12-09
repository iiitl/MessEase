package com.theayushyadav11.MessEase.ui.MessCommittee.viewModels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theayushyadav11.MessEase.Models.AprMenu
import com.theayushyadav11.MessEase.Models.Menu
import com.theayushyadav11.MessEase.RoomDatabase.MenuDataBase.MenuDao
import com.theayushyadav11.MessEase.utils.Constants.Companion.COMPARER
import com.theayushyadav11.MessEase.utils.Constants.Companion.MENU_FOR_APPROVAL
import com.theayushyadav11.MessEase.utils.Constants.Companion.databaseReference
import com.theayushyadav11.MessEase.utils.Constants.Companion.firestoreReference
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EditCompleteViewModel(private val dao: MenuDao) : ViewModel() {


    fun getEditedMenu(onResult:(Menu)->Unit) {
        viewModelScope.launch{
            dao.getEditedMenu().let {
                onResult(it)
            }
        }
    }
    // The menu goes to Firestore only: the PDF is built on the approver's phone when it is
    // needed, so nothing depends on Firebase Storage.
    fun sendToApprove(note: String, menu: Menu, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val key = databaseReference.push().key.toString()
        val aprMenu = AprMenu(
            key = key,
            note = note,
            date = Date(),
            menu = menu,
            displayDate = getCurrentTimeAndDate(),
            comp = getComp(menu)
        )
        firestoreReference.collection(MENU_FOR_APPROVAL).document(key).set(aprMenu).addOnCompleteListener {
            if (it.isSuccessful) {
                onSuccess()
            } else {
                onFailure(it.exception ?: Exception("Could not send the menu for approval"))
            }
        }
    }
    fun ifSameExists(comp:String,onResult: (Boolean) -> Unit,onError: (String) -> Unit)
    {
        firestoreReference.collection(MENU_FOR_APPROVAL).whereEqualTo(COMPARER,comp).get().addOnCompleteListener {

          if(it.isSuccessful)
          {
              if(it.result!!.isEmpty)
              {
                  onResult(false)
              }
              else
              {
                  onResult(true)
              }
          }
          else
          {
              onError(it.exception!!.message!!)
          }





        }
    }
 fun getComp(menu: Menu): String {
        var c=""
        for(i in menu.menu)
        {
            for(j in i.particulars)
            {
                c+=j.food
            }
        }
     Log.d("getComp ",c)
        return c
    }
    private fun getCurrentTimeAndDate(): String {
        val dateFormat = SimpleDateFormat("hh:mm a dd MMM yyyy", Locale.getDefault())
        val currentDate = Date()
        return dateFormat.format(currentDate)
    }
}