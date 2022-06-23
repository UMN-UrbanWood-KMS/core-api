$('#category').selectpicker({
    actionsBox: true,
    selectedTextFormat: 'values',
    title :'Select Category',
    selectAllText : 'All Categories'
});

$('#linktype').selectpicker({
    actionsBox: true,
    selectedTextFormat: 'values',
    title :'Select Type',
    selectAllText : 'All Types'
});

$(document).ready(function(){

    $('#resetBtn').click(function() {
        $('#search').val('');
        $('#category').val('');
        $('#linktype').val('');
        $('#sort').val('');
    });

    $('a').click(function(){
        $(this).addClass("visited");
    });

    $('#signup').on('click', function (e) {
        $("#myModal").modal();
        $("#myModalBody").text("");
        $.ajax({
            url: "/restlayer/uiinfo",
            cache: false,
            dataType: 'json'
        }).done(function (response) {
            $("#myModalBody").append(response[0].message);
        });
    });

    $('#contact').on('click', function (e) {
        $("#contactForm").trigger("reset");
        $("#contactModal").modal('toggle');
    });

    var maxLength = 1024;
    $('#message').keyup(function() {
        var textlen = maxLength - $(this).val().length;
        $('#rchars').text(textlen);
    });

    $("#contactForm").submit(function(e){
        // send ajax
        e.preventDefault();
        $('#category').val($('#category').serialize());

        $.ajax({
            url: '/submitMessage', // url where to submit the request
            type : "POST", // type of action POST || GET
            dataType : 'json', // data type
            contentType : "application/json; charset=utf-8",
            data : getFormData($("#contactForm")), // post data || get data
            success : function(result) {
                $("#contactModal").modal('toggle');
                $("#contactForm").trigger("reset");
                swal({
                    title: "Success!",
                    text: "Your response has been submitted successfully. Thank you.",
                    icon: "success"
                });
            },
            error: function(xhr) {
                swal({
                    title: "Oops!",
                    text: "We are experiencing some issues. Please try again later",
                    icon: "error"
                });
            }
        })
    });

    function getFormData($form){
        var unindexed_array = $form.serializeArray();
        var indexed_array = {};

        $.map(unindexed_array, function(n, i){
            indexed_array[n['name']] = n['value'];
        });

        return JSON.stringify(indexed_array);
    }


});