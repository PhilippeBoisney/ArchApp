package io.philippeboisney.detail

import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import io.philippeboisney.common.base.BaseViewModel
import io.philippeboisney.common.utils.Event
import io.philippeboisney.detail.domain.GetUserDetailUseCase
import io.philippeboisney.model.User
import io.philippeboisney.repository.AppDispatchers
import io.philippeboisney.repository.utils.Resource
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * A simple [BaseViewModel] that provide the data and handle logic to communicate with the model
 * for [DetailFragment].
 */
class DetailViewModel(private val getUserDetailUseCase: GetUserDetailUseCase,
                      private val dispatchers: AppDispatchers): BaseViewModel() {

    // PRIVATE DATA
    private lateinit var argsLogin: String
    private var userSource: LiveData<Resource<User>> = MutableLiveData()
    private var loadJob: Job? = null

    private val _user = MediatorLiveData<User>()
    val user: LiveData<User> get() = _user
    private val _isLoading = MutableLiveData<Resource.Status>()
    val isLoading: LiveData<Resource.Status> get() = _isLoading

    // PUBLIC ACTIONS ---
    fun loadDataWhenActivityStarts(login: String) {
        argsLogin = login
        getUserDetail(false)
    }

    fun reloadDataWhenUserRefreshes()
            = getUserDetail(true)

    fun userClicksOnAvatarImage(user: User)
            = navigate(DetailFragmentDirections.actionDetailFragmentToImageDetailFragment(user.avatarUrl))

    // ---

    private fun getUserDetail(forceRefresh: Boolean) {
        val login = argsLogin
        loadJob?.cancel()
        loadJob = viewModelScope.launch(dispatchers.main) {
            val newSource = withContext(dispatchers.io) { getUserDetailUseCase(forceRefresh = forceRefresh, login = login) }
            _user.removeSource(userSource) // We make sure there is only one source of livedata (allowing us properly refresh)
            _user.removeSource(newSource)
            userSource = newSource
            _user.addSource(newSource) {
                _user.value = it.data
                _isLoading.value = it.status
                if (it.status == Resource.Status.ERROR) _snackbarError.value = Event(R.string.an_error_happened)
            }
        }
    }
}